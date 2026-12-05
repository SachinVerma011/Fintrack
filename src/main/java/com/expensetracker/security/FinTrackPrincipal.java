package com.expensetracker.security;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

public final class FinTrackPrincipal extends User {

    private static final long serialVersionUID = 1L;

    private final String passwordFingerprint;

    public FinTrackPrincipal(
            String email,
            String password,
            String role,
            boolean enabled) {

        super(
                email,
                password,
                enabled,
                true,
                true,
                true,
                AuthorityUtils.createAuthorityList(role));

        this.passwordFingerprint =
                PasswordSessionFilter.fingerprint(password);
    }

    public String getPasswordFingerprint() {

        return passwordFingerprint;
    }
}