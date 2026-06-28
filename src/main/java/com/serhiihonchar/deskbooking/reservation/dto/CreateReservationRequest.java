package com.serhiihonchar.deskbooking.reservation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

@Schema(description = "Request body for creating a desk reservation")
public record CreateReservationRequest(

        @Schema(description = "Desk id to reserve", example = "1")
        @NotNull
        @Positive
        Long deskId,

        @Schema(description = "Booking date in ISO format", example = "2026-07-05")
        @NotNull
        @FutureOrPresent
        LocalDate bookingDate
) {
}