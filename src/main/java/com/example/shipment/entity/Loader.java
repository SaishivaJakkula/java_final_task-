package com.example.shipment.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Loads parcels onto vehicles at a hub. Loaders do not log in to the system. */
@Entity
@DiscriminatorValue("LOADER")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Loader extends Staff {

    public Loader(String name, String email, String phone) {
        super(name, email, phone);
    }

    @Override
    public StaffType getStaffType() {
        return StaffType.LOADER;
    }
}
