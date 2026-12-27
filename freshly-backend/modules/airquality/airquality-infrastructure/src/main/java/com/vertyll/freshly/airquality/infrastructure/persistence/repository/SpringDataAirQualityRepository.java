package com.vertyll.freshly.airquality.infrastructure.persistence.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.vertyll.freshly.airquality.infrastructure.persistence.document.AirQualityMeasurementDocument;

public interface SpringDataAirQualityRepository extends MongoRepository<AirQualityMeasurementDocument, UUID> {

    Optional<AirQualityMeasurementDocument> findFirstByStationIdOrderByMeasuredAtDesc(int stationId);

    long countByStationIdAndMeasuredAtBetween(int stationId, Instant from, Instant to);

    Window<AirQualityMeasurementDocument> findByStationIdAndMeasuredAtBetween(
        int stationId,
        Instant from,
        Instant to,
        ScrollPosition position,
        Limit limit,
        Sort sort
    );

    boolean existsByStationIdAndMeasuredAtGreaterThanEqual(int stationId, Instant threshold);

    long deleteByMeasuredAtLessThan(Instant threshold);
}
