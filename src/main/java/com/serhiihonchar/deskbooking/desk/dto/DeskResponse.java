package com.serhiihonchar.deskbooking.desk.dto;

import com.serhiihonchar.deskbooking.desk.Desk;
import com.serhiihonchar.deskbooking.desk.DeskFeature;
import com.serhiihonchar.deskbooking.location.dto.LocationResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Comparator;
import java.util.List;

@Schema(description = "Desk returned by the desk search endpoint")
public record DeskResponse(

        @Schema(description = "Internal desk identifier", example = "1")
        Long id,

        @Schema(description = "Human-readable desk code", example = "HM-001")
        String code,

        @Schema(description = "Floor number where the desk is located", example = "1")
        Integer floorNumber,

        @Schema(description = "Office area where the desk is located", example = "Open Space A")
        String area,

        @Schema(description = "Whether the desk is active in the system", example = "true")
        boolean active,

        @Schema(description = "Office location of the desk")
        LocationResponse location,

        @Schema(description = "Desk features")
        List<DeskFeature> features
) {

    public static DeskResponse from(Desk desk) {
        List<DeskFeature> sortedFeatures = desk.getFeatures()
                .stream()
                .sorted(Comparator.comparing(Enum::name))
                .toList();

        return new DeskResponse(
                desk.getId(),
                desk.getCode(),
                desk.getFloorNumber(),
                desk.getArea(),
                desk.isActive(),
                LocationResponse.from(desk.getLocation()),
                sortedFeatures
        );
    }
}
