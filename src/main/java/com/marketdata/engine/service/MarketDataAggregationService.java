
package com.marketdata.engine.service;

import com.marketdata.engine.model.Timeframe;
import com.marketdata.engine.repository.MarketDataAggregationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.Set;

@Service
public class MarketDataAggregationService {

    private static final Logger log =
            LoggerFactory.getLogger(MarketDataAggregationService.class);

    private static final Set<String> VALID_PRICE_TYPES =
            Set.of("BID", "ASK");

    private final MarketDataAggregationRepository aggregationRepository;

    public MarketDataAggregationService(
            MarketDataAggregationRepository aggregationRepository
    ) {
        this.aggregationRepository = aggregationRepository;
    }

    public long aggregate(
            Long instrumentId,
            Timeframe timeframe,
            String priceType,
            Instant fromInclusive,
            Instant toExclusive
    ) {

        validateRequest(
                instrumentId,
                timeframe,
                priceType,
                fromInclusive,
                toExclusive
        );

        Instant batchStart = fromInclusive;
        long totalInserted = 0;

        while (batchStart.isBefore(toExclusive)) {

            Instant batchEnd = getNextBatchBoundary(
                    batchStart,
                    timeframe,
                    toExclusive
            );

            long inserted;

            try {
                inserted = aggregationRepository.aggregate(
                        instrumentId,
                        timeframe,
                        priceType,
                        batchStart,
                        batchEnd
                );

            } catch (RuntimeException exception) {

                log.error(
                        "Aggregation failed: instrumentId={}, timeframe={}, priceType={}, batchStart={}, batchEnd={}",
                        instrumentId,
                        timeframe,
                        priceType,
                        batchStart,
                        batchEnd,
                        exception
                );

                throw exception;
            }

            totalInserted += inserted;

            log.info(
                    "Aggregation completed: instrumentId={}, timeframe={}, priceType={}, batchStart={}, batchEnd={}, inserted={}, totalInserted={}",
                    instrumentId,
                    timeframe,
                    priceType,
                    batchStart,
                    batchEnd,
                    inserted,
                    totalInserted
            );

            batchStart = batchEnd;
        }

        return totalInserted;
    }

    private void validateRequest(
            Long instrumentId,
            Timeframe timeframe,
            String priceType,
            Instant fromInclusive,
            Instant toExclusive
    ) {

        if (instrumentId == null || instrumentId <= 0) {
            throw new IllegalArgumentException(
                    "Instrument ID must be positive"
            );
        }

        if (timeframe == null || timeframe.isSourceTimeframe()) {
            throw new IllegalArgumentException(
                    "A valid target timeframe must be provided"
            );
        }

        if (priceType == null ||
                !VALID_PRICE_TYPES.contains(priceType)) {
            throw new IllegalArgumentException(
                    "Price type must be BID or ASK"
            );
        }

        if (fromInclusive == null || toExclusive == null) {
            throw new IllegalArgumentException(
                    "Aggregation dates must not be null"
            );
        }

        if (!fromInclusive.isBefore(toExclusive)) {
            throw new IllegalArgumentException(
                    "Start date must be earlier than end date"
            );
        }

        if (!isValidBoundary(fromInclusive, timeframe) ||
                !isValidBoundary(toExclusive, timeframe)) {

            throw new IllegalArgumentException(
                    "Aggregation range must align with UTC " +
                            timeframe + " candle boundaries"
            );
        }
    }

    private boolean isValidBoundary(
            Instant instant,
            Timeframe timeframe
    ) {

        var utc = instant.atZone(ZoneOffset.UTC);

        return switch (timeframe) {

            case M1, M5, M15, M30 ->
                    utc.getSecond() == 0
                            && utc.getNano() == 0
                            && utc.toEpochSecond() %
                            timeframe.getSeconds() == 0;

            case H1, H4 ->
                    utc.getMinute() == 0
                            && utc.getSecond() == 0
                            && utc.getNano() == 0
                            && utc.toEpochSecond() %
                            timeframe.getSeconds() == 0;

            case D1 ->
                    utc.toLocalTime().toSecondOfDay() == 0
                            && utc.getNano() == 0;

            case W1 ->
                    utc.getDayOfWeek().getValue() == 1
                            && utc.toLocalTime().toSecondOfDay() == 0
                            && utc.getNano() == 0;

            case MN1 ->
                    utc.getDayOfMonth() == 1
                            && utc.toLocalTime().toSecondOfDay() == 0
                            && utc.getNano() == 0;

            case S1 -> false;
        };
    }


    private Instant getNextBatchBoundary(
            Instant batchStart,
            Timeframe timeframe,
            Instant requestedEnd
    ) {

        Instant nextBoundary;

        var utc = batchStart.atZone(ZoneOffset.UTC);

        switch (timeframe) {

            case M1, M5, M15, M30, H1, H4, D1 -> {

                nextBoundary = utc.toLocalDate()
                        .plusDays(1)
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant();
            }

            case W1 -> {

                nextBoundary = utc.toLocalDate()
                        .plusWeeks(1)
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant();
            }

            case MN1 -> {

                nextBoundary = utc.toLocalDate()
                        .with(TemporalAdjusters.firstDayOfNextMonth())
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant();
            }

            case S1 -> throw new IllegalArgumentException(
                    "S1 cannot be aggregated"
            );

            default -> throw new IllegalArgumentException(
                    "Unsupported timeframe: " + timeframe
            );
        }

        return nextBoundary.isBefore(requestedEnd)
                ? nextBoundary
                : requestedEnd;
    }

}
