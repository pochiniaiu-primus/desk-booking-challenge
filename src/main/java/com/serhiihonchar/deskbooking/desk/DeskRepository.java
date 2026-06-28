package com.serhiihonchar.deskbooking.desk;

import com.serhiihonchar.deskbooking.reservation.ReservationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Set;

public interface DeskRepository extends JpaRepository<Desk, Long> {

    /**
     * Finds active desks that are not blocked by an ACTIVE reservation
     * on the requested booking date.
     *
     * The location is fetched together with the desk because it is a to-one association
     * and does not break SQL-level pagination.
     *
     * Cancelled reservations are intentionally ignored because they
     * should not block future desk availability.
     */
    @Query(
            value = """
                    SELECT d
                    FROM Desk d
                    JOIN FETCH d.location
                    WHERE d.active = true
                      AND (:locationId IS NULL OR d.location.id = :locationId)
                      AND NOT EXISTS (
                          SELECT r.id
                          FROM Reservation r
                          WHERE r.desk = d
                            AND r.bookingDate = :bookingDate
                            AND r.status = :activeStatus
                      )
                    """,
            countQuery = """
                    SELECT COUNT(d)
                    FROM Desk d
                    WHERE d.active = true
                      AND (:locationId IS NULL OR d.location.id = :locationId)
                      AND NOT EXISTS (
                          SELECT r.id
                          FROM Reservation r
                          WHERE r.desk = d
                            AND r.bookingDate = :bookingDate
                            AND r.status = :activeStatus
                      )
                    """
    )
    Page<Desk> searchAvailableDesks(
            @Param("bookingDate") LocalDate bookingDate,
            @Param("locationId") Long locationId,
            @Param("activeStatus") ReservationStatus activeStatus,
            Pageable pageable
    );

    /**
     * Finds active available desks and additionally requires each desk
     * to contain all requested features.
     *
     * The subquery counts how many requested features are present on the desk.
     * If this number equals the number of requested features, the desk contains
     * all requested features.
     */
    @Query(
            value = """
                    SELECT d
                    FROM Desk d
                    JOIN FETCH d.location
                    WHERE d.active = true
                      AND (:locationId IS NULL OR d.location.id = :locationId)
                      AND NOT EXISTS (
                          SELECT r.id
                          FROM Reservation r
                          WHERE r.desk = d
                            AND r.bookingDate = :bookingDate
                            AND r.status = :activeStatus
                      )
                      AND (
                          SELECT COUNT(DISTINCT feature)
                          FROM Desk featureDesk
                          JOIN featureDesk.features feature
                          WHERE featureDesk = d
                            AND feature IN :features
                      ) = :featureCount
                    """,
            countQuery = """
                    SELECT COUNT(d)
                    FROM Desk d
                    WHERE d.active = true
                      AND (:locationId IS NULL OR d.location.id = :locationId)
                      AND NOT EXISTS (
                          SELECT r.id
                          FROM Reservation r
                          WHERE r.desk = d
                            AND r.bookingDate = :bookingDate
                            AND r.status = :activeStatus
                      )
                      AND (
                          SELECT COUNT(DISTINCT feature)
                          FROM Desk featureDesk
                          JOIN featureDesk.features feature
                          WHERE featureDesk = d
                            AND feature IN :features
                      ) = :featureCount
                    """
    )
    Page<Desk> searchAvailableDesksWithFeatures(
            @Param("bookingDate") LocalDate bookingDate,
            @Param("locationId") Long locationId,
            @Param("activeStatus") ReservationStatus activeStatus,
            @Param("features") Set<DeskFeature> features,
            @Param("featureCount") long featureCount,
            Pageable pageable
    );
}