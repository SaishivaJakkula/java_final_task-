package com.example.shipment.repository;

import com.example.shipment.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    Optional<UserAccount> findByStaff_Id(Long staffId);

    boolean existsByEmailIgnoreCase(String email);
}
