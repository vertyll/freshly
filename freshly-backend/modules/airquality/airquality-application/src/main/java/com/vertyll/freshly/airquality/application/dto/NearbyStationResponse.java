package com.vertyll.freshly.airquality.application.dto;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.airquality.domain.model.Coordinates;
import com.vertyll.freshly.airquality.domain.model.Station;
import com.vertyll.freshly.airquality.domain.model.StationDistance;

public record NearbyStationResponse(NearbyStation station, double distanceInKm) {

    public record NearbyStation(
        String id,
        String name,
        @Nullable String city,
        @Nullable String address,
        CoordinatesResponse coordinates
    ) {
    }

    public record CoordinatesResponse(double latitude, double longitude) {

        private static CoordinatesResponse from(Coordinates coordinates) {
            return new CoordinatesResponse(coordinates.latitude(), coordinates.longitude());
        }
    }

    public static NearbyStationResponse from(StationDistance stationDistance) {
        Station station = stationDistance.station();
        return new NearbyStationResponse(
            new NearbyStation(
                String.valueOf(station.id()),
                station.name(),
                station.city(),
                station.address(),
                CoordinatesResponse.from(station.coordinates())
            ),
            Math.round(stationDistance.distanceInKm() * 100.0) / 100.0
        );
    }
}
