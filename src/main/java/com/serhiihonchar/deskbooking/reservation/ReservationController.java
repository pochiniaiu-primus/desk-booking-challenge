package com.serhiihonchar.deskbooking.reservation;

import com.serhiihonchar.deskbooking.common.dto.PageResponse;
import com.serhiihonchar.deskbooking.common.exception.ApiErrorResponse;
import com.serhiihonchar.deskbooking.reservation.dto.CreateReservationRequest;
import com.serhiihonchar.deskbooking.reservation.dto.ReservationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

    @GetMapping
    @Operation(
            summary = "Get current user's reservations",
            description = """
                    Returns reservations that belong to the current user.
                    The user is simulated with the X-User-Id header.
                    Results can optionally be filtered by reservation status.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Reservations returned"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<PageResponse<ReservationResponse>> getUserReservations(
            @Parameter(
                    description = "Simulated current user id",
                    required = true,
                    schema = @Schema(example = "serhii")
            )
            @RequestHeader("X-User-Id")
            @NotBlank
            String userId,

            @Parameter(description = "Optional reservation status filter. Example: ACTIVE")
            @RequestParam(required = false)
            ReservationStatus status,

            @Parameter(description = "Zero-based page number")
            @RequestParam(defaultValue = "0")
            @Min(0)
            int page,

            @Parameter(description = "Page size. Allowed range: 1-100")
            @RequestParam(defaultValue = "20")
            @Min(1)
            @Max(100)
            int size
    ) {
        PageResponse<ReservationResponse> response = reservationService.getUserReservations(
                userId,
                status,
                page,
                size
        );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/cancel")
    @Operation(
            summary = "Cancel a reservation",
            description = """
                    Cancels one active reservation that belongs to the current user.
                    The reservation is not deleted from the database.
                    Its status is changed from ACTIVE to CANCELLED and cancelledAt is set.
                    Past reservations cannot be cancelled.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Reservation cancelled",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Reservation not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Reservation cannot be cancelled",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
            )
    })
    public ResponseEntity<ReservationResponse> cancelReservation(
            @Parameter(
                    description = "Reservation id. Example: 1",
                    required = true
            )
            @PathVariable
            @Positive
            Long id,

            @Parameter(
                    description = "Simulated current user id",
                    required = true,
                    schema = @Schema(example = "serhii")
            )
            @RequestHeader("X-User-Id")
            @NotBlank
            String userId
    ) {
        ReservationResponse response = reservationService.cancelReservation(userId, id);

        return ResponseEntity.ok(response);
    }
}