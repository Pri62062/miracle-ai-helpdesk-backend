
package com.miracle.aihelpdesk.dto;

public record AuthResponse(
        Long id,
        String fullName,
        String email,
        String role,
        String message
) {
}
