package com.example.shipment.repository;

import com.example.shipment.dto.report.CityDeliveryCount;
import com.example.shipment.dto.report.StatusCount;
import com.example.shipment.entity.Shipment;
import com.example.shipment.entity.ShipmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    boolean existsByTrackingId(String trackingId);

    @EntityGraph(attributePaths = {"sourceHub", "destinationHub", "vehicle", "driver", "loader", "route"})
    Optional<Shipment> findByTrackingId(String trackingId);

    /** Locks the shipment row; every write path locks shipment, then vehicle, then driver, so they cannot deadlock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Shipment s where s.trackingId = :trackingId")
    Optional<Shipment> findByTrackingIdForUpdate(@Param("trackingId") String trackingId);

    @Override
    @EntityGraph(attributePaths = {"sourceHub", "destinationHub", "vehicle", "driver", "loader", "route"})
    Page<Shipment> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"sourceHub", "destinationHub", "vehicle", "driver", "loader", "route"})
    Page<Shipment> findByStatus(ShipmentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"sourceHub", "destinationHub", "vehicle", "driver", "loader", "route"})
    Page<Shipment> findByDriver_Id(Long driverId, Pageable pageable);

    /**
     * True when the driver already has an active route that is not this one. A driver may carry several
     * shipments together, but only on one vehicle travelling between the same two hubs.
     */
    @Query("""
            select case when count(s) > 0 then true else false end from Shipment s
            where s.driver.id = :driverId and s.status in :active
              and (s.vehicle.id <> :vehicleId or s.sourceHub.id <> :sourceHubId or s.destinationHub.id <> :destinationHubId)
            """)
    boolean driverHasOtherActiveRoute(@Param("driverId") Long driverId,
                                      @Param("active") Collection<ShipmentStatus> active,
                                      @Param("vehicleId") Long vehicleId,
                                      @Param("sourceHubId") Long sourceHubId,
                                      @Param("destinationHubId") Long destinationHubId);

    /** True when the vehicle is already being driven by someone else. */
    boolean existsByVehicle_IdAndStatusInAndDriver_IdNot(Long vehicleId, Collection<ShipmentStatus> statuses, Long driverId);

    boolean existsByDriver_IdAndStatusIn(Long driverId, Collection<ShipmentStatus> statuses);

    @Query("""
            select s from Shipment s
              join fetch s.sourceHub join fetch s.destinationHub
              left join fetch s.vehicle left join fetch s.driver
            where s.status not in :finished and s.expectedDeliveryAt < :now
            order by s.expectedDeliveryAt
            """)
    List<Shipment> findOverdue(@Param("finished") Collection<ShipmentStatus> finished, @Param("now") Instant now);

    @Query("""
            select new com.example.shipment.dto.report.CityDeliveryCount(h.city, count(s))
            from Shipment s join s.destinationHub h
            where s.status = com.example.shipment.entity.ShipmentStatus.DELIVERED
              and s.deliveredAt >= :from and s.deliveredAt < :to
            group by h.city
            order by count(s) desc, h.city
            """)
    List<CityDeliveryCount> countDeliveriesByCity(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select new com.example.shipment.dto.report.StatusCount(s.status, count(s))
            from Shipment s
            where s.createdAt >= :from and s.createdAt < :to
            group by s.status
            order by s.status
            """)
    List<StatusCount> countCreatedByStatus(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select s from Shipment s
              join fetch s.vehicle v join fetch s.driver left join fetch s.loader
              join fetch s.sourceHub join fetch s.destinationHub
            where s.assignedAt >= :from and s.assignedAt < :to
            order by v.registrationNumber, s.trackingId
            """)
    List<Shipment> findAssignedBetween(@Param("from") Instant from, @Param("to") Instant to);
}
