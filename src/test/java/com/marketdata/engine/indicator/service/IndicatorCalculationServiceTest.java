
package com.marketdata.engine.indicator.service;

import com.marketdata.engine.indicator.model.MarketCandle;
import com.marketdata.engine.indicator.repository.IndicatorCalculationRepository;
import com.marketdata.engine.indicator.repository.IndicatorRunRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import com.marketdata.engine.indicator.model.IndicatorCalculationResult;

class IndicatorCalculationServiceTest {

    @Test
    void shouldCalculateAndSaveIndicatorBatch() {

        IndicatorCalculationRepository calculationRepository =
                mock(IndicatorCalculationRepository.class);

        IndicatorRunRepository runRepository =
                mock(IndicatorRunRepository.class);

        IndicatorCalculationService service =
                new IndicatorCalculationService(
                        calculationRepository,
                        runRepository
                );

        Instant fromTime =
                Instant.parse("2026-01-01T00:00:00Z");

        Instant toTime =
                Instant.parse("2026-01-02T00:00:00Z");

        MarketCandle candle1 = new MarketCandle(
                101L,
                fromTime,
                2000, 2002, 1998, 2001, 100
        );

        MarketCandle candle2 = new MarketCandle(
                102L,
                fromTime.plusSeconds(1),
                2001, 2004, 2000, 2003, 120
        );

        when(runRepository.startRun(
                1L, "S1", "BID", "DUKASCOPY",
                fromTime, toTime
        )).thenReturn(10L);

        when(calculationRepository.fetchCandleBatch(
                eq(1L),
                eq("S1"),
                eq("BID"),
                eq("DUKASCOPY"),
                eq(fromTime),
                eq(toTime),
                nullable(Instant.class),
                nullable(Long.class),
                eq(5000)
        )).thenAnswer(invocation -> {

            Instant lastTime = invocation.getArgument(6);

            if (lastTime == null) {
                return List.of(candle1, candle2);
            }

            return List.of();
        });

        IndicatorCalculationResult result = service.calculateIndicators(
                1L,
                "S1",
                "BID",
                fromTime,
                toTime
        );

        assertEquals(10L, result.runId());
        assertEquals(2L, result.candlesProcessed());

        verify(calculationRepository, times(1))
                .saveIndicatorBatch(
                        eq(List.of(101L, 102L)),
                        anyList()
                );

        verify(runRepository).updateProgress(
                eq(10L),
                eq(candle2.candleTime()),
                eq(2L)
        );

        verify(runRepository).completeRun(10L);
    }

    @Test
    void shouldRejectUnsupportedTimeframe() {

        IndicatorCalculationRepository calculationRepository =
                mock(IndicatorCalculationRepository.class);

        IndicatorRunRepository runRepository =
                mock(IndicatorRunRepository.class);

        IndicatorCalculationService service =
                new IndicatorCalculationService(
                        calculationRepository,
                        runRepository
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculateIndicators(
                        1L,
                        "M2",
                        "BID",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2026-01-02T00:00:00Z")
                )
        );

        verifyNoInteractions(runRepository);
    }

    @Test
    void shouldRejectUnsupportedPriceType() {

        IndicatorCalculationRepository calculationRepository =
                mock(IndicatorCalculationRepository.class);

        IndicatorRunRepository runRepository =
                mock(IndicatorRunRepository.class);

        IndicatorCalculationService service =
                new IndicatorCalculationService(
                        calculationRepository,
                        runRepository
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculateIndicators(
                        1L,
                        "S1",
                        "MID",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2026-01-02T00:00:00Z")
                )
        );

        verifyNoInteractions(runRepository);
    }
}
