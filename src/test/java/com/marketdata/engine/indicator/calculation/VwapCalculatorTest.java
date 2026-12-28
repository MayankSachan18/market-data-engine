
package com.marketdata.engine.indicator.calculation;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class VwapCalculatorTest {

    @Test
    void shouldCalculateVwap() {

        VwapCalculator calculator = new VwapCalculator();

        Instant time = Instant.parse("2026-01-01T10:00:00Z");

        Double first = calculator.calculate(
                time, 110, 90, 100, 10
        );

        Double second = calculator.calculate(
                time.plusSeconds(60), 120, 100, 110, 20
        );

        assertEquals(100.0, first, 0.000001);

        assertEquals(
                (100.0 * 10 + (110.0 * 20)) / 30.0,
                second,
                0.000001
        );
    }

    @Test
    void shouldResetAtNewUtcDay() {

        VwapCalculator calculator = new VwapCalculator();

        Instant firstDay =
                Instant.parse("2026-01-01T23:59:00Z");

        Instant nextDay =
                Instant.parse("2026-01-02T00:00:00Z");

        calculator.calculate(firstDay, 110, 90, 100, 10);

        Double nextDayVwap = calculator.calculate(
                nextDay, 220, 180, 200, 5
        );

        assertEquals(200.0, nextDayVwap, 0.000001);
    }

    @Test
    void shouldReturnNullWhenVolumeIsZero() {

        VwapCalculator calculator = new VwapCalculator();

        Double result = calculator.calculate(
                Instant.parse("2026-01-01T10:00:00Z"),
                110, 90, 100, 0
        );

        assertNull(result);
    }

    @Test
    void shouldRejectNegativeVolume() {

        VwapCalculator calculator = new VwapCalculator();

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        Instant.now(), 110, 90, 100, -10
                )
        );
    }
}
