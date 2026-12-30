package com.vertyll.freshly.airquality.infrastructure.web.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.jspecify.annotations.Nullable;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vertyll.freshly.airquality.application.dto.MeasurementResponse;
import com.vertyll.freshly.airquality.application.dto.NearbyStationResponse;
import com.vertyll.freshly.airquality.application.dto.StationRankingResponse;
import com.vertyll.freshly.airquality.application.dto.StatisticsResponse;
import com.vertyll.freshly.airquality.application.dto.SyncReport;
import com.vertyll.freshly.airquality.application.port.inbound.command.AirQualitySyncUseCase;
import com.vertyll.freshly.airquality.application.port.inbound.query.AirQualityQueryUseCase;
import com.vertyll.freshly.airquality.application.security.AirQualityPermission;
import com.vertyll.freshly.airquality.domain.model.AnalysisWindow;
import com.vertyll.freshly.airquality.domain.model.Coordinates;
import com.vertyll.freshly.airquality.domain.model.RankingLimit;
import com.vertyll.freshly.airquality.domain.model.SearchRadius;
import com.vertyll.freshly.lang.page.ListResponse;
import com.vertyll.freshly.lang.page.PagedResponse;
import com.vertyll.freshly.web.http.PageQuery;
import com.vertyll.freshly.web.http.TotalCount;
import com.vertyll.freshly.web.security.PublicEndpoint;
import com.vertyll.freshly.web.security.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@Tag(name = "Air quality", description = "The measuring stations and what they measure")
@RequestMapping("/air-quality")
@RequiredArgsConstructor
@Validated
public class AirQualityController {
    private static final int USUAL_LIMIT = 50;
    private static final String DEFAULT_DAYS = "7";
    private static final String PUBLIC_DATA = "government public-health data";
    private static final String DEFAULT_RADIUS = "10";
    private static final String DEFAULT_LIMIT = "10";

    private final AirQualityQueryUseCase queries;
    private final AirQualitySyncUseCase sync;

    @GetMapping("/stations/{stationId}/current")
    @PublicEndpoint(PUBLIC_DATA)
    @Operation(summary = "Get the latest measurement of a station")
    public MeasurementResponse current(@PathVariable int stationId) {
        return queries.currentFor(stationId);
    }

    @GetMapping("/stations/{stationId}/history")
    @PublicEndpoint(PUBLIC_DATA)
    @Operation(summary = "Get the measurements of a station over the last days")
    public PagedResponse<MeasurementResponse> history(
        @PathVariable int stationId,
        @RequestParam(defaultValue = DEFAULT_DAYS) @Min(1) @Max(90) int days,
        @Valid PageQuery page,
        @RequestHeader(name = TotalCount.PREFER, required = false) @Nullable String prefer
    ) {
        AnalysisWindow window = AnalysisWindow.ofDaysStrict(days);

        return queries.historyFor(stationId, window, page.toPageRequest(USUAL_LIMIT, prefer));
    }

    @GetMapping("/stations/{stationId}/statistics")
    @PublicEndpoint(PUBLIC_DATA)
    @Operation(summary = "Get the statistics of a station over the last days")
    public StatisticsResponse statistics(
        @PathVariable int stationId,
        @RequestParam(defaultValue = DEFAULT_DAYS) @Min(1) @Max(90) int days
    ) {
        return queries.statisticsFor(stationId, AnalysisWindow.ofDaysStrict(days));
    }

    @GetMapping("/ranking")
    @PublicEndpoint(PUBLIC_DATA)
    @Operation(summary = "Get the stations ranked by the quality of their air")
    public ListResponse<StationRankingResponse> ranking(
        @RequestParam(defaultValue = DEFAULT_DAYS) @Min(1) @Max(90) int days,
        @RequestParam(defaultValue = DEFAULT_LIMIT) @Min(RankingLimit.MIN) @Max(RankingLimit.MAX) int limit
    ) {
        return ListResponse.of(queries.ranking(AnalysisWindow.ofDaysStrict(days), RankingLimit.of(limit)));
    }

    @GetMapping("/stations/nearby")
    @PublicEndpoint(PUBLIC_DATA)
    @Operation(summary = "Get the stations within a radius of a point")
    public ListResponse<NearbyStationResponse> nearby(
        @RequestParam double latitude,
        @RequestParam double longitude,
        @RequestParam(name = "radius_km", defaultValue = DEFAULT_RADIUS) @DecimalMin(
            "" + SearchRadius.MIN_KM
        ) @DecimalMax("" + SearchRadius.MAX_KM) double radiusKm
    ) {
        return ListResponse.of(queries.stationsNear(new Coordinates(latitude, longitude), SearchRadius.of(radiusKm)));
    }

    @PostMapping("/synchronizations")
    @RequirePermission(AirQualityPermission.Values.AIRQUALITY_SYNC)
    @Operation(summary = "Fetch the measurements of every station now")
    public SyncReport synchronize() {
        return sync.syncAll();
    }

    @PostMapping("/purges")
    @RequirePermission(AirQualityPermission.Values.AIRQUALITY_PURGE)
    @Operation(summary = "Remove the measurements past their retention")
    public PurgeReport purge() {
        return new PurgeReport(sync.purgeExpired());
    }

    public record PurgeReport(long removed) {
    }
}
