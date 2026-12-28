
package com.marketdata.engine.indicator.calculation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MovingAverageCalculatorTest {

    @Test
    void shouldCalculateSmaAfterFullWarmup() {

        MovingAverageCalculator calculator =
                new MovingAverageCalculator(3);

        assertNull(calculator.calculateSma(10));
        assertNull(calculator.calculateSma(20));

        assertEquals(20.0,
                calculator.calculateSma(30), 0.000001);

        assertEquals(30.0,
                calculator.calculateSma(40), 0.000001);
    }

    @Test
    void shouldCalculateEmaUsingSmaInitialization() {

        MovingAverageCalculator calculator =
                new MovingAverageCalculator(3);

        assertNull(calculator.calculateEma(10));
        assertNull(calculator.calculateEma(20));

        assertEquals(20.0,
                calculator.calculateEma(30), 0.000001);

        assertEquals(30.0,
                calculator.calculateEma(40), 0.000001);
    }

    @Test
    void shouldRejectInvalidPeriod() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new MovingAverageCalculator(0)
        );
    }

    @Test
    void shouldRejectNonFinitePrices() {

        MovingAverageCalculator calculator =
                new MovingAverageCalculator(3);

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateSma(Double.NaN)
        );
    }
}
