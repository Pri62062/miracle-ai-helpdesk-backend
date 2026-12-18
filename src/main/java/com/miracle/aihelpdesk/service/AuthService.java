
package com.miracle.aihelpdesk.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.exception.ResourceNotFoundException;
import com.miracle.aihelpdesk.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    // Employee Registration
    @Transactional
    public User register(String fullName, String email, String password) {

        // Normalize email
        email = email.trim().toLowerCase();

        // Check duplicate email
        if (userRepository.existsByEmail(email)) {

            throw new ResourceNotFoundException(
                    "Email is already registered"
            );
        }

        // Create employee
        User user = new User();

        user.setFullName(fullName.trim());
        user.setEmail(email);

        // Hash password before storing
        user.setPassword(passwordEncoder.encode(password));

        // Save employee
        return userRepository.save(user);
    }

    // Employee Login
    public User login(String email, String rawPassword) {

        // Normalize email
        email = email.trim().toLowerCase();

        // Find employee
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Invalid email or password"
                        )
                );

        // Verify password
        boolean passwordMatches = passwordEncoder.matches(
                rawPassword,
                user.getPassword()
        );

        if (!passwordMatches) {

            throw new ResourceNotFoundException(
                    "Invalid email or password"
            );
        }

        return user;
    }
}
