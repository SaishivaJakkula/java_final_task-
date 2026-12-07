package com.example.shipment.service;

import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.vehicle.VehicleRequest;
import com.example.shipment.dto.vehicle.VehicleResponse;
import com.example.shipment.entity.Vehicle;
import com.example.shipment.exception.ConflictException;
import com.example.shipment.exception.ResourceNotFoundException;
import com.example.shipment.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicles;

    @Transactional
    public VehicleResponse create(VehicleRequest request) {
        String registration = request.registrationNumber().trim();
        if (vehicles.existsByRegistrationNumberIgnoreCase(registration)) {
            throw new ConflictException("Registration number " + registration + " already exists");
        }
        Vehicle vehicle = vehicles.save(request.type().create(registration));
        log.info("Registered {} {}", vehicle.getType(), registration);
        return VehicleResponse.from(vehicle);
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> list(Pageable pageable) {
        return PageResponse.from(vehicles.findAll(pageable).map(VehicleResponse::from));
    }

    @Transactional(readOnly = true)
    public VehicleResponse get(Long id) {
        return VehicleResponse.from(find(id));
    }

    /** A vehicle that is still carrying shipments cannot be taken out of service. */
    @Transactional
    public VehicleResponse setActive(Long id, boolean active) {
        Vehicle vehicle = vehicles.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + id));
        if (active) {
            vehicle.activate();
        } else {
            if (vehicle.hasLoad()) {
                throw new ConflictException("Vehicle " + vehicle.getRegistrationNumber()
                        + " still carries " + vehicle.getCurrentLoadKg() + " kg and cannot be deactivated");
            }
            vehicle.deactivate();
        }
        log.info("Vehicle {} active={}", vehicle.getRegistrationNumber(), active);
        return VehicleResponse.from(vehicle);
    }

    private Vehicle find(Long id) {
        return vehicles.findById(id).orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + id));
    }
}
