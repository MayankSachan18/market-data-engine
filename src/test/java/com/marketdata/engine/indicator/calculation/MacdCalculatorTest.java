
package com.marketdata.engine.indicator.calculation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MacdCalculatorTest {

    @Test
    void shouldReturnNullDuringInitialWarmup() {

        MacdCalculator calculator = new MacdCalculator();

        for (int i = 1; i <= 25; i++) {
            MacdCalculator.Result result =
                    calculator.calculate(i);

            assertNull(result.macdLine());
            assertNull(result.signalLine());
            assertNull(result.histogram());
        }
    }

    @Test
    void shouldCalculateMacdLineAfter26Prices() {

        MacdCalculator calculator = new MacdCalculator();

        MacdCalculator.Result result = null;

        for (int i = 1; i <= 26; i++) {
            result = calculator.calculate(i);
        }

        assertNotNull(result);
        assertNotNull(result.macdLine());
        assertNull(result.signalLine());
        assertNull(result.histogram());
    }

    @Test
    void shouldCalculateSignalAndHistogramAfterWarmup() {

        MacdCalculator calculator = new MacdCalculator();

        MacdCalculator.Result result = null;

        for (int i = 1; i <= 34; i++) {
            result = calculator.calculate(i);
        }

        assertNotNull(result.macdLine());
        assertNotNull(result.signalLine());
        assertNotNull(result.histogram());

        assertEquals(
                result.macdLine() - result.signalLine(),
                result.histogram(),
                0.000001
        );
    }
}
