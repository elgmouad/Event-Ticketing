package com.eventticketing.booking.service;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class HoldExpiryJob {

    private final HoldExpiryService expiry;

    HoldExpiryJob(HoldExpiryService expiry) {
        this.expiry = expiry;
    }

    @Scheduled(fixedDelayString = "${booking.expiry-interval}", initialDelayString = "${booking.expiry-interval}")
    void run() {
        expiry.expireOverdueHolds();
    }
}
