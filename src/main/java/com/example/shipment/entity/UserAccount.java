package com.example.shipment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Login credentials. Drivers and dispatchers are linked to their staff record; the admin is not. */
@Entity
@Table(name = "user_accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    // Eager: needed on every authenticated request, and avoids proxies of the abstract Staff type.
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "staff_id", unique = true)
    private Staff staff;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public UserAccount(String email, String passwordHash, Role role, Staff staff) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.staff = staff;
    }

    public void disable() {
        this.enabled = false;
    }

    public Long getStaffId() {
        return staff == null ? null : staff.getId();
    }
}
