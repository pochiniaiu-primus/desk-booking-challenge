package com.serhiihonchar.deskbooking.desk;

import com.serhiihonchar.deskbooking.common.dto.PageResponse;
import com.serhiihonchar.deskbooking.desk.dto.DeskResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/api/desks")
@Validated
@Tag(name = "Desks", description = "Desk search endpoints")
public class DeskController {

    private final DeskService deskService;

    public DeskController(DeskService deskService) {
        this.deskService = deskService;
    }

    @GetMapping
    @Operation(
            summary = "Search available desks",
            description = """
                    Returns active desks that are available for the requested date.
                    Optional filters can be used for office location and desk features.
                    A desk is considered unavailable if it has an ACTIVE reservation for the requested date.
                    """
    )
    public ResponseEntity<PageResponse<DeskResponse>> searchAvailableDesks(
            @Parameter(description = "Booking date in ISO format. Example: 2026-07-01", required = true)
            @RequestParam
            @FutureOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @Parameter(description = "Optional location id filter. Example: 1")
            @RequestParam(required = false)
            Long locationId,

            @Parameter(
                    description = "Optional desk features. Repeat the parameter to request multiple features. " +
                            "Example: features=DUAL_MONITOR&features=QUIET_AREA"
            )
            @RequestParam(required = false)
            Set<DeskFeature> features,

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
        PageResponse<DeskResponse> response = deskService.searchAvailableDesks(
                date,
                locationId,
                features,
                page,
                size
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get desk details",
            description = "Returns one desk by id, including location and features."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Desk found"),
            @ApiResponse(responseCode = "400", description = "Invalid desk id"),
            @ApiResponse(responseCode = "404", description = "Desk not found")
    })
    public ResponseEntity<DeskResponse> getDeskById(
            @Parameter(description = "Desk id. Example: 1", required = true)
            @PathVariable
            @Positive
            Long id
    ) {
        return ResponseEntity.ok(deskService.getDeskById(id));
    }
}