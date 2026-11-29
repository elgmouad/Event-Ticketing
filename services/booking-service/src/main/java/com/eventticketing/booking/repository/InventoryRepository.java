package com.eventticketing.booking.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class InventoryRepository {

    /** A category with the data of its event. */
    public record Stock(UUID categoryId, UUID eventId, String eventTitle, Instant eventStartsAt, String eventStatus,
            String name, BigDecimal price, String currency, int capacity, int reserved) {

        public int available() {
            return capacity - reserved;
        }
    }

    private static final String SELECT_STOCK = """
            select s.category_id, s.event_id, e.title, e.starts_at, e.status, s.name, s.price, s.currency,
                s.capacity, s.reserved
            from category_stock s join event_replica e on e.event_id = s.event_id
            """;

    private final JdbcClient database;

    public InventoryRepository(JdbcClient database) {
        this.database = database;
    }

    public void saveEvent(UUID eventId, String title, Instant startsAt, String status) {
        database.sql("""
                        insert into event_replica (event_id, title, starts_at, status)
                        values (:eventId, :title, :startsAt, :status)
                        on conflict (event_id) do update
                        set title = excluded.title, starts_at = excluded.starts_at, status = excluded.status
                        """)
                .param("eventId", eventId)
                .param("title", title)
                .param("startsAt", startsAt.atOffset(ZoneOffset.UTC))
                .param("status", status)
                .update();
    }

    /**
     * Never changes the reserved tickets. After publication a capacity can only increase (BR-11), so keeping the
     * largest value also protects against an older answer that arrives late.
     */
    public void saveCategory(UUID categoryId, UUID eventId, String name, BigDecimal price, String currency,
            int capacity) {
        database.sql("""
                        insert into category_stock (category_id, event_id, name, price, currency, capacity)
                        values (:categoryId, :eventId, :name, :price, :currency, :capacity)
                        on conflict (category_id) do update
                        set name = excluded.name, price = excluded.price,
                            capacity = greatest(category_stock.capacity, excluded.capacity)
                        """)
                .param("categoryId", categoryId)
                .param("eventId", eventId)
                .param("name", name)
                .param("price", price)
                .param("currency", currency)
                .param("capacity", capacity)
                .update();
    }

    public Optional<Stock> find(UUID eventId, UUID categoryId) {
        return database.sql(SELECT_STOCK + " where s.event_id = :eventId and s.category_id = :categoryId")
                .param("eventId", eventId)
                .param("categoryId", categoryId)
                .query((row, number) -> map(row))
                .optional();
    }

    public List<Stock> ofEvent(UUID eventId) {
        return database.sql(SELECT_STOCK + " where s.event_id = :eventId order by s.name")
                .param("eventId", eventId)
                .query((row, number) -> map(row))
                .list();
    }

    /**
     * Checks and reserves in one statement. The database locks the row, so concurrent requests run one after the
     * other and the condition is checked again with the new value.
     */
    public boolean reserve(UUID categoryId, int quantity) {
        return database.sql("""
                        update category_stock set reserved = reserved + :quantity
                        where category_id = :categoryId and reserved + :quantity <= capacity
                        """)
                .param("categoryId", categoryId)
                .param("quantity", quantity)
                .update() == 1;
    }

    /** Frees reserved tickets. The check constraint refuses to free more than what is reserved. */
    public void release(UUID categoryId, int quantity) {
        database.sql("update category_stock set reserved = reserved - :quantity where category_id = :categoryId")
                .param("categoryId", categoryId)
                .param("quantity", quantity)
                .update();
    }

    private static Stock map(java.sql.ResultSet row) throws java.sql.SQLException {
        return new Stock(row.getObject("category_id", UUID.class), row.getObject("event_id", UUID.class),
                row.getString("title"), row.getObject("starts_at", OffsetDateTime.class).toInstant(),
                row.getString("status"), row.getString("name"), row.getBigDecimal("price"),
                row.getString("currency"), row.getInt("capacity"), row.getInt("reserved"));
    }
}
