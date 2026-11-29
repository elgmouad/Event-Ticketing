package com.eventticketing.auth.model;

/** Roles are cumulative: an account can hold several of them. */
public enum Role {
    CUSTOMER,
    ORGANIZER,
    ADMIN
}
