package com.serhiihonchar.deskbooking.location.dto;

import com.serhiihonchar.deskbooking.location.Location;

public record LocationResponse(
        Long id,
        String name,
        String city,
        String address
) {

    public static LocationResponse from(Location location) {
        return new LocationResponse(
                location.getId(),
                location.getName(),
                location.getCity(),
                location.getAddress()
        );
    }
}