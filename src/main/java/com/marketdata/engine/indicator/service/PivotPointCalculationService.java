
package com.marketdata.engine.indicator.service;

import com.marketdata.engine.indicator.calculation.PivotPointCalculator;
import com.marketdata.engine.indicator.model.MarketCandle;
import com.marketdata.engine.indicator.repository.IndicatorCalculationRepository;
import com.marketdata.engine.indicator.repository.PivotPointRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class PivotPointCalculationService {

    private static final int BATCH_SIZE = 5_000;

    private static final String DATA_SOURCE = "DUKASCOPY_AGG";

    private final IndicatorCalculationRepository calculationRepository;
    private final PivotPointRepository pivotPointRepository;

    public PivotPointCalculationService(
            IndicatorCalculationRepository calculationRepository,
            PivotPointRepository pivotPointRepository
    ) {
        this.calculationRepository = calculationRepository;
        this.pivotPointRepository = pivotPointRepository;
    }

    public long calculate(
            long instrumentId,
            String priceType,
            String pivotPeriod,
            Instant fromTime,
            Instant toTime
    ) {
        if (instrumentId <= 0) {
            throw new IllegalArgumentException(
                    "Instrument ID must be positive"
            );
        }

        if (!"BID".equals(priceType) && !"ASK".equals(priceType)) {
            throw new IllegalArgumentException(
                    "Unsupported price type: " + priceType
            );
        }

        if (pivotPeriod == null ||
                !List.of("DAY", "WEEK", "MONTH").contains(pivotPeriod)) {
            throw new IllegalArgumentException(
                    "Unsupported pivot period: " + pivotPeriod
            );
        }

        if (fromTime == null || toTime == null ||
                !fromTime.isBefore(toTime)) {
            throw new IllegalArgumentException(
                    "Invalid pivot calculation time range"
            );
        }

        String timeframe = switch (pivotPeriod) {
            case "DAY" -> "D1";
            case "WEEK" -> "W1";
            case "MONTH" -> "MN1";
            default -> throw new IllegalArgumentException(
                    "Unsupported pivot period: " + pivotPeriod
            );
        };

        PivotPointCalculator calculator = new PivotPointCalculator();

        MarketCandle previousCandle =
                calculationRepository.fetchPreviousCandle(
                        instrumentId,
                        timeframe,
                        priceType,
                        DATA_SOURCE,
                        fromTime
                );

        Instant lastCandleTime = null;
        Long lastCandleId = null;

        long calculatedCount = 0;

        while (true) {

            List<MarketCandle> candles =
                    calculationRepository.fetchCandleBatch(
                            instrumentId,
                            timeframe,
                            priceType,
                            DATA_SOURCE,
                            fromTime,
                            toTime,
                            lastCandleTime,
                            lastCandleId,
                            BATCH_SIZE
                    );

            if (candles.isEmpty()) {
                break;
            }

            for (MarketCandle currentCandle : candles) {

                if (previousCandle != null) {

                    PivotPointCalculator.PivotPoints points =
                            calculator.calculate(
                                    previousCandle.high(),
                                    previousCandle.low(),
                                    previousCandle.close()
                            );

                    Instant sourcePeriodEnd =
                            getNextPeriodStart(
                                    previousCandle.candleTime(),
                                    pivotPeriod
                            );

                    Instant effectivePeriodStart = currentCandle.candleTime();

                    pivotPointRepository.savePivotPoints(
                            instrumentId,
                            priceType,
                            DATA_SOURCE,
                            pivotPeriod,
                            effectivePeriodStart,
                            previousCandle.candleTime(),
                            sourcePeriodEnd,
                            points
                    );

                    calculatedCount++;
                }

                previousCandle = currentCandle;
            }

            MarketCandle lastCandle =
                    candles.get(candles.size() - 1);

            lastCandleTime = lastCandle.candleTime();
            lastCandleId = lastCandle.marketDataId();
        }

        return calculatedCount;
    }

    private Instant getNextPeriodStart(
            Instant periodStart,
            String pivotPeriod
    ) {
        return switch (pivotPeriod) {
            case "DAY" -> periodStart
                    .atZone(java.time.ZoneOffset.UTC)
                    .plusDays(1)
                    .toInstant();

            case "WEEK" -> periodStart
                    .atZone(java.time.ZoneOffset.UTC)
                    .plusWeeks(1)
                    .toInstant();

            case "MONTH" -> periodStart
                    .atZone(java.time.ZoneOffset.UTC)
                    .plusMonths(1)
                    .toInstant();

            default -> throw new IllegalArgumentException(
                    "Unsupported pivot period: " + pivotPeriod
            );
        };
    }
}
