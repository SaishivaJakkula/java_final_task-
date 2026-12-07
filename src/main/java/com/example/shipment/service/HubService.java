package com.example.shipment.service;

import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.hub.HubRequest;
import com.example.shipment.dto.hub.HubResponse;
import com.example.shipment.entity.Hub;
import com.example.shipment.exception.ConflictException;
import com.example.shipment.exception.ResourceNotFoundException;
import com.example.shipment.repository.HubRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class HubService {

    private final HubRepository hubs;

    @Transactional
    public HubResponse create(HubRequest request) {
        String name = request.name().trim();
        if (hubs.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A hub named '" + name + "' already exists");
        }
        Hub hub = hubs.save(new Hub(name, request.type(), request.city().trim(), request.capacityKg()));
        log.info("Created {} {} ({})", hub.getType(), hub.getId(), hub.getName());
        return HubResponse.from(hub);
    }

    @Transactional(readOnly = true)
    public PageResponse<HubResponse> list(Pageable pageable) {
        return PageResponse.from(hubs.findAll(pageable).map(HubResponse::from));
    }

    @Transactional(readOnly = true)
    public HubResponse get(Long id) {
        return HubResponse.from(findHub(id));
    }

    @Transactional(readOnly = true)
    public Hub findHub(Long id) {
        return hubs.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hub not found: " + id));
    }
}
