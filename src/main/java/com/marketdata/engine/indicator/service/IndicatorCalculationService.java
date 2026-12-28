
package com.marketdata.engine.indicator.service;

import com.marketdata.engine.indicator.calculation.IndicatorCalculator;
import com.marketdata.engine.indicator.model.IndicatorValues;
import com.marketdata.engine.indicator.model.MarketCandle;
import com.marketdata.engine.indicator.repository.IndicatorCalculationRepository;
import com.marketdata.engine.indicator.repository.IndicatorRunRepository;
import org.springframework.stereotype.Service;
import com.marketdata.engine.indicator.model.IndicatorCalculationResult;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class IndicatorCalculationService {

    private static final int BATCH_SIZE = 5_000;

    private static final Set<String> VALID_TIMEFRAMES = Set.of(
            "S1", "M1", "M5", "M15", "M30",
            "H1", "H4", "D1", "W1", "MN1"
    );

    private static final Set<String> VALID_PRICE_TYPES = Set.of(
            "BID", "ASK"
    );

    private final IndicatorCalculationRepository calculationRepository;
    private final IndicatorRunRepository runRepository;

    public IndicatorCalculationService(
            IndicatorCalculationRepository calculationRepository,
            IndicatorRunRepository runRepository
    ) {
        this.calculationRepository = calculationRepository;
        this.runRepository = runRepository;
    }

    public IndicatorCalculationResult calculateIndicators(
            long instrumentId,
            String timeframe,
            String priceType,
            Instant fromTime,
            Instant toTime
    ) {

        // Validate instrument
        if (instrumentId <= 0) {
            throw new IllegalArgumentException(
                    "Instrument ID must be positive"
            );
        }

        // Validate timeframe
        if (timeframe == null || !VALID_TIMEFRAMES.contains(timeframe)) {
            throw new IllegalArgumentException(
                    "Unsupported timeframe: " + timeframe
            );
        }

        // Validate price type
        if (priceType == null || !VALID_PRICE_TYPES.contains(priceType)) {
            throw new IllegalArgumentException(
                    "Unsupported price type: " + priceType
            );
        }

        // Validate calculation time range
        if (fromTime == null || toTime == null || !fromTime.isBefore(toTime)) {
            throw new IllegalArgumentException(
                    "Invalid calculation time range"
            );
        }

        // Select source according to timeframe
        String dataSource = timeframe.equals("S1")
                ? "DUKASCOPY"
                : "DUKASCOPY_AGG";

        // Daily VWAP is supported; weekly and monthly VWAP are disabled
        boolean vwapEnabled =
                !timeframe.equals("W1") &&
                        !timeframe.equals("MN1");

        // Start calculation run
        long runId = runRepository.startRun(
                instrumentId,
                timeframe,
                priceType,
                dataSource,
                fromTime,
                toTime
        );

        long totalProcessed = 0;

        Instant lastCandleTime = null;
        Long lastCandleId = null;

        // Keep one calculator alive across all batches
        // so indicator calculation state is preserved.
        IndicatorCalculator calculator =
                new IndicatorCalculator(vwapEnabled);

        try {

            while (true) {

                // Fetch next candle batch
                List<MarketCandle> candles =
                        calculationRepository.fetchCandleBatch(
                                instrumentId,
                                timeframe,
                                priceType,
                                dataSource,
                                fromTime,
                                toTime,
                                lastCandleTime,
                                lastCandleId,
                                BATCH_SIZE
                        );

                if (candles.isEmpty()) {
                    break;
                }

                List<Long> marketDataIds =
                        new ArrayList<>(candles.size());

                List<IndicatorValues> indicatorValues =
                        new ArrayList<>(candles.size());

                // Calculate indicators chronologically
                for (MarketCandle candle : candles) {

                    IndicatorValues values =
                            calculator.calculate(candle);

                    marketDataIds.add(candle.marketDataId());
                    indicatorValues.add(values);
                }

                // Save this batch atomically
                calculationRepository.saveIndicatorBatch(
                        marketDataIds,
                        indicatorValues
                );

                // Update pagination position
                MarketCandle lastCandle =
                        candles.get(candles.size() - 1);

                lastCandleTime = lastCandle.candleTime();
                lastCandleId = lastCandle.marketDataId();

                totalProcessed += candles.size();

                // Record progress after successful batch save
                runRepository.updateProgress(
                        runId,
                        lastCandleTime,
                        totalProcessed
                );
            }

            // Mark run completed
            runRepository.completeRun(runId);

            return new IndicatorCalculationResult(
                    runId,
                    totalProcessed
            );

        } catch (Exception exception) {

            // Mark run failed
            runRepository.failRun(
                    runId,
                    exception.getMessage() != null
                            ? exception.getMessage()
                            : exception.getClass().getSimpleName()
            );

            throw new IllegalStateException(
                    "Indicator calculation failed for run " + runId,
                    exception
            );
        }
    }
}
