package com.example.shipment.repository;

import com.example.shipment.entity.RouteEdge;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RouteEdgeRepository extends JpaRepository<RouteEdge, Long> {

    @Override
    @EntityGraph(attributePaths = {"fromHub", "toHub"})
    Page<RouteEdge> findAll(Pageable pageable);

    boolean existsByFromHub_IdAndToHub_Id(Long fromHubId, Long toHubId);

    /** Loads the whole road network with both hubs in one query (no N+1). */
    @Query("select e from RouteEdge e join fetch e.fromHub join fetch e.toHub order by e.id")
    List<RouteEdge> findAllWithHubs();
}
