
package com.marketdata.engine.indicator.calculation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdxCalculatorTest {

    @Test
    void shouldReturnNullDuringWarmup() {

        AdxCalculator calculator = new AdxCalculator(3);

        AdxCalculator.Result result =
                calculator.calculate(10, 8, 9);

        assertNull(result.adx());
        assertNull(result.plusDi());
        assertNull(result.minusDi());
    }

    @Test
    void shouldCalculateDirectionalIndicators() {

        AdxCalculator calculator = new AdxCalculator(3);

        calculator.calculate(10, 8, 9);
        calculator.calculate(12, 9, 11);
        calculator.calculate(14, 10, 13);

        AdxCalculator.Result result =
                calculator.calculate(16, 11, 15);

        assertNotNull(result.plusDi());
        assertNotNull(result.minusDi());

        assertTrue(result.plusDi() > result.minusDi());
        assertNull(result.adx());
    }

    @Test
    void shouldCalculateAdxAfterDxWarmup() {

        AdxCalculator calculator = new AdxCalculator(3);

        AdxCalculator.Result result = null;

        for (int i = 0; i <= 6; i++) {
            double close = 100 + (i * 2);

            result = calculator.calculate(
                    close + 2,
                    close - 1,
                    close
            );
        }

        assertNotNull(result);
        assertNotNull(result.adx());
        assertTrue(result.adx() >= 0 && result.adx() <= 100);
    }

    @Test
    void shouldRejectInvalidPeriod() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AdxCalculator(0)
        );
    }

    @Test
    void shouldRejectInvalidOhlc() {

        AdxCalculator calculator = new AdxCalculator(14);

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(10, 12, 11)
        );
    }
}
