
package com.marketdata.engine.indicator.calculation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PivotPointCalculatorTest {

    private final PivotPointCalculator calculator =
            new PivotPointCalculator();

    @Test
    void shouldCalculateStandardPivotPoints() {

        PivotPointCalculator.PivotPoints result =
                calculator.calculate(110, 90, 100);

        assertEquals(100.0, result.pivot(), 0.000001);

        assertEquals(110.0, result.resistance1(), 0.000001);
        assertEquals(120.0, result.resistance2(), 0.000001);
        assertEquals(130.0, result.resistance3(), 0.000001);

        assertEquals(90.0, result.support1(), 0.000001);
        assertEquals(80.0, result.support2(), 0.000001);
        assertEquals(70.0, result.support3(), 0.000001);
    }

    @Test
    void shouldRejectInvalidOhlc() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(90, 110, 100)
        );
    }
}
