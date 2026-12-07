package com.example.shipment.dto.staff;

import com.example.shipment.entity.Driver;
import com.example.shipment.entity.Staff;
import com.example.shipment.entity.StaffType;

public record StaffResponse(Long id, String name, String email, String phone, StaffType type,
                            String licenseNumber, boolean canLogIn, boolean active) {

    public static StaffResponse from(Staff staff) {
        String license = staff instanceof Driver driver ? driver.getLicenseNumber() : null;
        return new StaffResponse(staff.getId(), staff.getName(), staff.getEmail(), staff.getPhone(),
                staff.getStaffType(), license, staff.getStaffType().loginRole().isPresent(), staff.isActive());
    }
}
