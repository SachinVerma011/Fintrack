
package com.expensetracker.service;

import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User registerUser(RegistrationDto dto) {

        String email = dto.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Email is already registered.");
        }

        if (!dto.getPassword().equals(
                dto.getConfirmPassword())) {

            throw new IllegalArgumentException(
                    "Passwords do not match.");
        }

        if (dto.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Password is too long.");
        }

        User user = new User();

        user.setName(dto.getName().trim());
        user.setEmail(email);

        user.setPassword(
                passwordEncoder.encode(dto.getPassword()));

        user.setRole("ROLE_USER");

        return userRepository.save(user);
    }

    public User findByEmail(String email) {

        return userRepository.findByEmail(
                email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found."));
    }
}
