package com.example.shipment.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@DiscriminatorValue("DISPATCHER")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Dispatcher extends Staff {

    public Dispatcher(String name, String email, String phone) {
        super(name, email, phone);
    }

    @Override
    public StaffType getStaffType() {
        return StaffType.DISPATCHER;
    }
}
