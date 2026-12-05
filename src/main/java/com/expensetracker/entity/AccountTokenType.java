package com.expensetracker.entity;

import java.time.Duration;

public enum AccountTokenType {

    EMAIL_VERIFICATION(Duration.ofHours(24)),

    PASSWORD_RESET(Duration.ofMinutes(15));

    private final Duration validity;

    AccountTokenType(Duration validity) {
        this.validity = validity;
    }

    public Duration getValidity() {
        return validity;
    }
}