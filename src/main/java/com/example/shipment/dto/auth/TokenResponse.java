package com.example.shipment.dto.auth;

import com.example.shipment.entity.Role;

public record TokenResponse(String token, String tokenType, long expiresInSeconds, String email, Role role) {
}
