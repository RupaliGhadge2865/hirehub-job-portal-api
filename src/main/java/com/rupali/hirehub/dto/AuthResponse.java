package com.rupali.hirehub.dto;

import com.rupali.hirehub.entity.Role;

public record AuthResponse(String token, String tokenType, String name, String email, Role role) {

    public static AuthResponse bearer(String token, String name, String email, Role role) {
        return new AuthResponse(token, "Bearer", name, email, role);
    }
}
