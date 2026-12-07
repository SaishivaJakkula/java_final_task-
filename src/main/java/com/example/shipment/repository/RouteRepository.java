package com.example.shipment.repository;

import com.example.shipment.entity.Route;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RouteRepository extends JpaRepository<Route, Long> {

    @Override
    @EntityGraph(attributePaths = {"sourceHub", "destinationHub"})
    Page<Route> findAll(Pageable pageable);

    /** Route with its stops and each stop's hub in one query. */
    @Query("""
            select distinct r from Route r
              join fetch r.sourceHub join fetch r.destinationHub
              left join fetch r.stops st left join fetch st.hub
            where r.id = :id
            """)
    Optional<Route> findWithStops(@Param("id") Long id);
}
