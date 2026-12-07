package com.example.shipment.service;

import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.staff.StaffRequest;
import com.example.shipment.dto.staff.StaffResponse;
import com.example.shipment.entity.Dispatcher;
import com.example.shipment.entity.Driver;
import com.example.shipment.entity.Loader;
import com.example.shipment.entity.Role;
import com.example.shipment.entity.ShipmentStatus;
import com.example.shipment.entity.Staff;
import com.example.shipment.entity.StaffType;
import com.example.shipment.entity.UserAccount;
import com.example.shipment.exception.BadRequestException;
import com.example.shipment.exception.ConflictException;
import com.example.shipment.exception.ResourceNotFoundException;
import com.example.shipment.repository.DispatcherRepository;
import com.example.shipment.repository.DriverRepository;
import com.example.shipment.repository.LoaderRepository;
import com.example.shipment.repository.ShipmentRepository;
import com.example.shipment.repository.StaffRepository;
import com.example.shipment.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Optional;

/** Drivers, dispatchers and loaders. Drivers and dispatchers get a login at the same time. */
@Slf4j
@Service
@RequiredArgsConstructor
public class StaffService {

    private final StaffRepository staff;
    private final DriverRepository drivers;
    private final DispatcherRepository dispatchers;
    private final LoaderRepository loaders;
    private final UserAccountRepository users;
    private final ShipmentRepository shipments;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public StaffResponse create(StaffRequest request) {
        String email = request.email().trim().toLowerCase();
        if (staff.existsByEmailIgnoreCase(email) || users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email " + email + " is already registered");
        }
        Optional<Role> loginRole = request.type().loginRole();
        if (loginRole.isPresent() && !StringUtils.hasText(request.password())) {
            throw new BadRequestException("password is required for a " + request.type());
        }
        if (loginRole.isEmpty() && StringUtils.hasText(request.password())) {
            throw new BadRequestException("A " + request.type() + " does not log in; leave password empty");
        }

        Staff member = staff.save(newMember(request, email));
        loginRole.ifPresent(role ->
                users.save(new UserAccount(email, passwordEncoder.encode(request.password()), role, member)));
        log.info("Created {} {} ({})", member.getStaffType(), member.getId(), email);
        return StaffResponse.from(member);
    }

    @Transactional(readOnly = true)
    public PageResponse<StaffResponse> list(StaffType type, Pageable pageable) {
        Page<? extends Staff> page;
        if (type == null) {
            page = staff.findAll(pageable);
        } else {
            page = switch (type) {
                case DRIVER -> drivers.findAll(pageable);
                case DISPATCHER -> dispatchers.findAll(pageable);
                case LOADER -> loaders.findAll(pageable);
            };
        }
        return PageResponse.from(page.map(StaffResponse::from));
    }

    @Transactional(readOnly = true)
    public StaffResponse get(Long id) {
        return StaffResponse.from(find(id));
    }

    /** Soft delete: history must keep pointing at the person, so staff are deactivated, never removed. */
    @Transactional
    public StaffResponse deactivate(Long id) {
        Staff member = find(id);
        if (member.getStaffType() == StaffType.DRIVER
                && shipments.existsByDriver_IdAndStatusIn(id, ShipmentStatus.ACTIVE)) {
            throw new ConflictException(member.getName() + " still has shipments in progress");
        }
        member.deactivate();
        users.findByStaff_Id(id).ifPresent(UserAccount::disable);
        log.info("Deactivated {} {} ({})", member.getStaffType(), id, member.getEmail());
        return StaffResponse.from(member);
    }

    private static Staff newMember(StaffRequest request, String email) {
        String name = request.name().trim();
        return switch (request.type()) {
            case DRIVER -> {
                if (!StringUtils.hasText(request.licenseNumber())) {
                    throw new BadRequestException("licenseNumber is required for a driver");
                }
                yield new Driver(name, email, request.phone(), request.licenseNumber().trim());
            }
            case DISPATCHER -> new Dispatcher(name, email, request.phone());
            case LOADER -> new Loader(name, email, request.phone());
        };
    }

    private Staff find(Long id) {
        return staff.findById(id).orElseThrow(() -> new ResourceNotFoundException("Staff member not found: " + id));
    }
}
