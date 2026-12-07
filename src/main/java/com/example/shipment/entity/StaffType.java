package com.example.shipment.entity;

import java.util.Optional;

/** Kinds of staff. Drivers and dispatchers log in; loaders work at hubs and have no login. */
public enum StaffType {
    DRIVER(Role.DRIVER),
    DISPATCHER(Role.DISPATCHER),
    LOADER(null);

    private final Role loginRole;

    StaffType(Role loginRole) {
        this.loginRole = loginRole;
    }

    public Optional<Role> loginRole() {
        return Optional.ofNullable(loginRole);
    }
}
