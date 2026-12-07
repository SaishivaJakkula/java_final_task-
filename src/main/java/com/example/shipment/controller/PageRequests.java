package com.example.shipment.controller;

import com.example.shipment.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

/** Builds a safe Pageable for every list endpoint: bounded page size and only whitelisted sort fields. */
final class PageRequests {

    private PageRequests() {
    }

    static Pageable of(int page, int size, int maxSize, String sort, Sort.Direction direction, Set<String> sortable) {
        if (page < 0) {
            throw new BadRequestException("page must be 0 or more");
        }
        if (size < 1 || size > maxSize) {
            throw new BadRequestException("size must be between 1 and " + maxSize);
        }
        if (!sortable.contains(sort)) {
            throw new BadRequestException("sort must be one of " + sortable);
        }
        // Secondary sort on id keeps paging stable when the main sort field has ties.
        return PageRequest.of(page, size, Sort.by(direction, sort).and(Sort.by(Sort.Direction.ASC, "id")));
    }
}
