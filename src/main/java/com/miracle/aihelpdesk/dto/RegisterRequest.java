
package com.miracle.aihelpdesk.dto;

public record RegisterRequest(
        String fullName,
        String email,
        String password
) {
}
