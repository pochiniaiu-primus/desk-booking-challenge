package com.serhiihonchar.deskbooking.reservation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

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
}