package com.example.shipment.dto.auth;

import com.example.shipment.entity.Role;
import com.example.shipment.entity.UserAccount;

public record CurrentUserResponse(String email, Role role, Long staffId) {

    public static CurrentUserResponse from(UserAccount user) {
        return new CurrentUserResponse(user.getEmail(), user.getRole(), user.getStaffId());
    }
}
