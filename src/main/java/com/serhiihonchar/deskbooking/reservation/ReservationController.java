package com.serhiihonchar.deskbooking.reservation;

import com.serhiihonchar.deskbooking.reservation.dto.CreateReservationRequest;
import com.serhiihonchar.deskbooking.reservation.dto.ReservationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.serhiihonchar.deskbooking.common.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.media.Content;

@RestController
@RequestMapping("/api/reservations")
@Validated
@Tag(name = "Reservations", description = "Reservation management endpoints")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @Operation(
            summary = "Create a reservation",
            description = """
                    Creates an active reservation for the current user.
                    The user is simulated with the X-User-Id header.
                    A desk can only have one active reservation for the same date.
                    A user can only have one active reservation for the same date.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Reservation created",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Desk not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Reservation conflict",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<ReservationResponse> createReservation(
            @Parameter(
                    description = "Simulated current user id",
                    required = true,
                    schema = @Schema(example = "serhii")
            )
            @RequestHeader("X-User-Id")
            @NotBlank
            String userId,

            @Valid
            @RequestBody
            CreateReservationRequest request
    ) {
        ReservationResponse response = reservationService.createReservation(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
