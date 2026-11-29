package com.eventticketing.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingEvent;
import com.eventticketing.booking.model.BookingStatus;
import com.eventticketing.booking.repository.BookingEventStore;
import com.eventticketing.booking.repository.BookingViewRepository;
import com.eventticketing.booking.service.BookingCommandService;
import com.eventticketing.booking.service.BookingProblem;
import com.eventticketing.booking.service.BookingTransitions;
import com.eventticketing.booking.service.EventDirectory.EventData;
import com.eventticketing.booking.service.HoldExpiryService;
import com.eventticketing.booking.service.HoldService;
import com.eventticketing.booking.service.InventoryService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

/** Time is controlled by the tests, so that nothing has to wait for ten minutes. */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        // The scheduled job runs very often, so that the tests also cover it.
        "booking.expiry-interval=PT0.2S"
})
@Import({PostgresTestConfiguration.class, TestTokensConfiguration.class, EventDirectoryTestConfiguration.class,
        HoldExpiryTests.TestClockConfiguration.class})
class HoldExpiryTests {

    @TestConfiguration(proxyBeanMethods = false)
    static class TestClockConfiguration {

        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock();
        }
    }

    static class MutableClock extends Clock {

        private volatile Duration offset = Duration.ZERO;

        void advance(Duration duration) {
            offset = offset.plus(duration);
        }

        @Override
        public Instant instant() {
            return Instant.now().plus(offset);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    @Autowired
    private MutableClock clock;

    @Autowired
    private HoldService holds;

    @Autowired
    private HoldExpiryService expiry;

    @Autowired
    private InventoryService inventory;

    @Autowired
    private BookingCommandService commands;

    @Autowired
    private BookingTransitions transitions;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private BookingViewRepository bookings;

    @Autowired
    private BookingEventStore eventStore;

    @Autowired
    private EventDirectoryTestConfiguration.StubEventDirectory directory;

    @Test
    void aHoldStaysUntilItsDeadline() {
        EventData event = directory.publish(10, "1.00");
        Booking booking = hold(UUID.randomUUID(), event, 2);

        clock.advance(Duration.ofMinutes(9));
        expiry.expireOverdueHolds();

        assertThat(status(booking)).isEqualTo(BookingStatus.HELD);
        assertThat(available(event)).isEqualTo(8);
    }

    @Test
    void theScheduledJobExpiresAnOverdueHoldAndReleasesItsTickets() throws InterruptedException {
        EventData event = directory.publish(10, "1.00");
        Booking booking = hold(UUID.randomUUID(), event, 2);

        clock.advance(Duration.ofMinutes(11));

        for (int attempt = 0; attempt < 100 && status(booking) == BookingStatus.HELD; attempt++) {
            Thread.sleep(100);
        }
        assertThat(status(booking)).isEqualTo(BookingStatus.EXPIRED);
        assertThat(available(event)).isEqualTo(10);
        assertThat(Booking.replay(eventStore.history(booking.id())).status()).isEqualTo(BookingStatus.EXPIRED);
    }

    @Test
    void runningTheExpiryManyTimesReleasesTheTicketsOnce() throws Exception {
        EventData event = directory.publish(10, "1.00");
        Booking overdue = hold(UUID.randomUUID(), event, 3);
        clock.advance(Duration.ofMinutes(11));
        // This hold is still active: releasing the first one twice would also free these tickets.
        hold(UUID.randomUUID(), event, 4);

        runTogether(8, expiry::expireOverdueHolds);
        expiry.expireOverdueHolds();

        assertThat(available(event)).isEqualTo(6);
        assertThat(eventStore.history(overdue.id())).extracting(BookingEvent::type)
                .containsExactly("TicketsHeld", "HoldExpired");
    }

    @Test
    void ofTwoChangesMadeFromTheSameStateOnlyOneIsSaved() {
        EventData event = directory.publish(10, "1.00");
        Booking booking = hold(UUID.randomUUID(), event, 3);
        expire(booking);

        // A second writer that still has the old state is refused.
        assertThatThrownBy(() -> expire(booking))
                .isInstanceOf(DuplicateKeyException.class);

        assertThat(available(event)).isEqualTo(10);
    }

    @Test
    void aCustomerCanBookAgainAsSoonAsTheHoldHasEnded() {
        EventData event = directory.publish(4, "1.00");
        UUID customer = UUID.randomUUID();
        Booking first = hold(customer, event, 4);
        clock.advance(Duration.ofMinutes(10));

        Booking second = hold(customer, event, 4);

        assertThat(second.status()).isEqualTo(BookingStatus.HELD);
        assertThat(status(first)).isEqualTo(BookingStatus.EXPIRED);
        assertThat(available(event)).isZero();
    }

    @Test
    void anOverdueHoldCanNoLongerBeConfirmedOrCancelled() {
        EventData event = directory.publish(4, "0.00");
        UUID customer = UUID.randomUUID();
        Booking booking = hold(customer, event, 4);
        clock.advance(Duration.ofMinutes(10));

        assertThatThrownBy(() -> commands.checkout(customer, booking.id(), UUID.randomUUID().toString()))
                .isInstanceOf(BookingProblem.class);
        assertThatThrownBy(() -> commands.cancel(customer, booking.id()))
                .isInstanceOf(BookingProblem.class);

        assertThat(status(booking)).isEqualTo(BookingStatus.EXPIRED);
        assertThat(available(event)).isEqualTo(4);
    }

    private Booking hold(UUID customerId, EventData event, int quantity) {
        return holds.hold(customerId, UUID.randomUUID().toString(), event.id(),
                event.ticketCategories().getFirst().id(), quantity);
    }

    private void expire(Booking booking) {
        transaction.executeWithoutResult(
                state -> transitions.apply(booking, new BookingEvent.HoldExpired(booking.id(), clock.instant())));
    }

    private BookingStatus status(Booking booking) {
        return bookings.find(booking.id()).orElseThrow().status();
    }

    private int available(EventData event) {
        return inventory.availability(event.id()).getFirst().available();
    }

    private static void runTogether(int times, Runnable task) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(times)) {
            List<Future<?>> runs = new ArrayList<>();
            for (int i = 0; i < times; i++) {
                runs.add(executor.submit(() -> {
                    start.await();
                    task.run();
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> run : runs) {
                run.get();
            }
        }
    }
}
