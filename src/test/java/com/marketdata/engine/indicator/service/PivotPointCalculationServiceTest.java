
package com.marketdata.engine.indicator.service;

import com.marketdata.engine.indicator.calculation.PivotPointCalculator;
import com.marketdata.engine.indicator.model.MarketCandle;
import com.marketdata.engine.indicator.repository.IndicatorCalculationRepository;
import com.marketdata.engine.indicator.repository.PivotPointRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;

class PivotPointCalculationServiceTest {

    @Test
    void shouldMakeFridayPivotsEffectiveOnMonday() {

        IndicatorCalculationRepository calculationRepository =
                mock(IndicatorCalculationRepository.class);

        PivotPointRepository pivotPointRepository =
                mock(PivotPointRepository.class);

        PivotPointCalculationService service =
                new PivotPointCalculationService(
                        calculationRepository,
                        pivotPointRepository
                );

        Instant friday = Instant.parse("2026-12-25T00:00:00Z");
        Instant saturday = Instant.parse("2026-12-26T00:00:00Z");
        Instant monday = Instant.parse("2026-12-28T00:00:00Z");

        MarketCandle fridayCandle = new MarketCandle(
                101L, friday, 100, 110, 90, 100, 1000
        );

        MarketCandle mondayCandle = new MarketCandle(
                102L, monday, 100, 120, 95, 115, 1200
        );

        when(calculationRepository.fetchCandleBatch(
                eq(1L),
                eq("D1"),
                eq("BID"),
                eq("DUKASCOPY_AGG"),
                any(Instant.class),
                any(Instant.class),
                nullable(Instant.class),
                nullable(Long.class),
                eq(5000)
        )).thenAnswer(invocation -> {
            Long lastId = invocation.getArgument(7);

            if (lastId == null) {
                return List.of(fridayCandle);
            }

            if (lastId.equals(101L)) {
                return List.of(mondayCandle);
            }

            return List.of();
        });

        long result = service.calculate(
                1L,
                "BID",
                "DAY",
                friday,
                Instant.parse("2026-12-29T00:00:00Z")
        );

        assertEquals(1, result);

        verify(pivotPointRepository).savePivotPoints(
                eq(1L),
                eq("BID"),
                eq("DUKASCOPY_AGG"),
                eq("DAY"),
                eq(monday),
                eq(friday),
                eq(saturday),
                any(PivotPointCalculator.PivotPoints.class)
        );
    }

    @Test
    void shouldRejectUnsupportedPivotPeriod() {

        IndicatorCalculationRepository calculationRepository =
                mock(IndicatorCalculationRepository.class);

        PivotPointRepository pivotPointRepository =
                mock(PivotPointRepository.class);

        PivotPointCalculationService service =
                new PivotPointCalculationService(
                        calculationRepository,
                        pivotPointRepository
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculate(
                        1L,
                        "BID",
                        "YEAR",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2026-02-01T00:00:00Z")
                )
        );

        verifyNoInteractions(calculationRepository);
        verifyNoInteractions(pivotPointRepository);
    }

    @Test
    void shouldRejectUnsupportedPriceType() {

        IndicatorCalculationRepository calculationRepository =
                mock(IndicatorCalculationRepository.class);

        PivotPointRepository pivotPointRepository =
                mock(PivotPointRepository.class);

        PivotPointCalculationService service =
                new PivotPointCalculationService(
                        calculationRepository,
                        pivotPointRepository
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculate(
                        1L,
                        "MID",
                        "DAY",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2026-02-01T00:00:00Z")
                )
        );

        verifyNoInteractions(calculationRepository);
        verifyNoInteractions(pivotPointRepository);
    }
}
