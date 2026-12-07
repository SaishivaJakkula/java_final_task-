package com.example.shipment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@DiscriminatorValue("DRIVER")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Driver extends Staff {

    @Column(name = "license_number", length = 30)
    private String licenseNumber;

    public Driver(String name, String email, String phone, String licenseNumber) {
        super(name, email, phone);
        this.licenseNumber = licenseNumber;
    }

    @Override
    public StaffType getStaffType() {
        return StaffType.DRIVER;
    }
}
