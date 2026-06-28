package com.serhiihonchar.deskbooking.reservation.dto;

import com.serhiihonchar.deskbooking.desk.dto.DeskResponse;
import com.serhiihonchar.deskbooking.reservation.Reservation;
import com.serhiihonchar.deskbooking.reservation.ReservationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;

@Schema(description = "Reservation returned by the reservations API")
public record ReservationResponse(

        @Schema(description = "Internal reservation identifier", example = "1")
        Long id,

        @Schema(description = "User who owns the reservation", example = "serhii")
        String userId,

        @Schema(description = "Reserved booking date", example = "2026-07-05")
        LocalDate bookingDate,

        @Schema(description = "Reservation status", example = "ACTIVE")
        ReservationStatus status,

        @Schema(description = "Time when the reservation was created")
        Instant createdAt,

        @Schema(description = "Time when the reservation was cancelled, if applicable")
        Instant cancelledAt,

        @Schema(description = "Reserved desk")
        DeskResponse desk
) {

    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getUserId(),
                reservation.getBookingDate(),
                reservation.getStatus(),
                reservation.getCreatedAt(),
                reservation.getCancelledAt(),
                DeskResponse.from(reservation.getDesk())
        );
    }
}