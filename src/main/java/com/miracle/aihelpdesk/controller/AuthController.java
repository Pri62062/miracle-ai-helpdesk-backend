
package com.miracle.aihelpdesk.controller;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import com.miracle.aihelpdesk.dto.AuthResponse;
import com.miracle.aihelpdesk.dto.LoginRequest;
import com.miracle.aihelpdesk.dto.RegisterRequest;
import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.security.JwtService;
import com.miracle.aihelpdesk.service.AuthService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    @Value("${app.cookie.secure:false}")
    private boolean secureCookie;

    @Value("${app.cookie.same-site:Lax}")
    private String sameSite;

    // Create JWT authentication cookie
    private ResponseCookie createAuthCookie(String token) {

        return ResponseCookie
                .from("access_token", token)
                .httpOnly(true)
                .secure(secureCookie)
                .path("/")
                .maxAge(Duration.ofMillis(86400000))
                .sameSite(sameSite)
                .build();
    }

    // Initialize CSRF token and return it to the frontend
    @GetMapping("/csrf")
    public ResponseEntity<String> getCsrfToken(CsrfToken csrfToken) {

        String token = csrfToken.getToken();

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(token);
    }

    // User Registration
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @RequestBody RegisterRequest request) {

        User user = authService.register(
                request.fullName(),
                request.email(),
                request.password()
        );

        AuthResponse response = new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                "Registration successful"
        );

        return ResponseEntity.ok(response);
    }

    // User Login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @RequestBody LoginRequest request) {

        User user = authService.login(
                request.email(),
                request.password()
        );

        String token = jwtService.generateToken(user);
        ResponseCookie cookie = createAuthCookie(token);

        AuthResponse response = new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                "Login successful"
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(response);
    }

    // Get currently logged-in user
    @GetMapping("/me")
    public ResponseEntity<AuthResponse> getCurrentUser(
            Authentication authentication) {

        User user = (User) authentication.getPrincipal();

        AuthResponse response = new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                "User details fetched successfully"
        );

        return ResponseEntity.ok(response);
    }

    // User Logout
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {

        ResponseCookie cookie = ResponseCookie
                .from("access_token", "")
                .httpOnly(true)
                .secure(secureCookie)
                .path("/")
                .maxAge(Duration.ZERO)
                .sameSite(sameSite)
                .build();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }
}
