
package com.marketdata.engine.indicator.calculation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RsiCalculatorTest {

    @Test
    void shouldReturnNullDuringWarmup() {

        RsiCalculator calculator = new RsiCalculator(3);

        assertNull(calculator.calculate(10));
        assertNull(calculator.calculate(11));
        assertNull(calculator.calculate(12));
    }

    @Test
    void shouldCalculateRsiForContinuousGains() {

        RsiCalculator calculator = new RsiCalculator(3);

        calculator.calculate(10);
        calculator.calculate(11);
        calculator.calculate(12);

        assertEquals(
                100.0,
                calculator.calculate(13),
                0.000001
        );
    }

    @Test
    void shouldCalculateRsiForContinuousLosses() {

        RsiCalculator calculator = new RsiCalculator(3);

        calculator.calculate(13);
        calculator.calculate(12);
        calculator.calculate(11);

        assertEquals(
                0.0,
                calculator.calculate(10),
                0.000001
        );
    }

    @Test
    void shouldReturnFiftyWhenPricesDoNotChange() {

        RsiCalculator calculator = new RsiCalculator(3);

        calculator.calculate(10);
        calculator.calculate(10);
        calculator.calculate(10);

        assertEquals(
                50.0,
                calculator.calculate(10),
                0.000001
        );
    }

    @Test
    void shouldRejectInvalidPeriod() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RsiCalculator(0)
        );
    }
}
