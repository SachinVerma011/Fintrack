
package com.expensetracker.service;

import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    private final UserRepository userRepository;

    @org.springframework.beans.factory.annotation.Value(
        "${fintrack.email.verification-required:false}"
    )
    private boolean verificationRequired;

    public CustomUserDetailsService(
            UserRepository userRepository) {

        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        User user = userRepository.findByEmail(
                email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Invalid email or password."));

        return new com.expensetracker.security.FinTrackPrincipal(
                user.getEmail(),
                user.getPassword(),
                user.getRole(),
                !(verificationRequired && !user.isEmailVerified()));
    }
}
