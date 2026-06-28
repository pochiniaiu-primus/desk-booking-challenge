package com.serhiihonchar.deskbooking.reservation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByDesk_IdAndBookingDateAndStatus(
            Long deskId,
            LocalDate bookingDate,
            ReservationStatus status
    );

    boolean existsByUserIdAndBookingDateAndStatus(
            String userId,
            LocalDate bookingDate,
            ReservationStatus status
    );

    /**
     * Finds reservations that belong to one user.
     *
     * Desk and location are fetched together with the reservation because they are
     * to-one associations and do not break SQL-level pagination.
     *
     * Desk features are intentionally not JOIN FETCHED here because they are a collection.
     * They are loaded efficiently through @BatchSize on Desk.features during DTO mapping.
     */
    @Query(
            value = """
                    SELECT r
                    FROM Reservation r
                    JOIN FETCH r.desk d
                    JOIN FETCH d.location
                    WHERE r.userId = :userId
                      AND (:status IS NULL OR r.status = :status)
                    """,
            countQuery = """
                    SELECT COUNT(r)
                    FROM Reservation r
                    WHERE r.userId = :userId
                      AND (:status IS NULL OR r.status = :status)
                    """
    )
    Page<Reservation> findUserReservations(
            @Param("userId") String userId,
            @Param("status") ReservationStatus status,
            Pageable pageable
    );

    /**
     * Loads one reservation owned by a user with all data required for the response.
     *
     * Fetching the features collection is safe here because this query loads only one
     * reservation and does not use pagination.
     */
    @Query("""
            SELECT DISTINCT r
            FROM Reservation r
            JOIN FETCH r.desk d
            JOIN FETCH d.location
            LEFT JOIN FETCH d.features
            WHERE r.id = :id
              AND r.userId = :userId
            """)
    Optional<Reservation> findByIdAndUserIdWithDetails(
            @Param("id") Long id,
            @Param("userId") String userId
    );
}