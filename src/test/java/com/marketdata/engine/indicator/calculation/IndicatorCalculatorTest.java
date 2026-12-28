
package com.marketdata.engine.indicator.calculation;

import com.marketdata.engine.indicator.model.IndicatorValues;
import com.marketdata.engine.indicator.model.MarketCandle;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class IndicatorCalculatorTest {

    @Test
    void shouldCalculateIndicatorsForSequentialCandles() {

        IndicatorCalculator calculator =
                new IndicatorCalculator(true);

        IndicatorValues result = null;

        for (int i = 1; i <= 250; i++) {

            double close = 2000.0 + i;

            MarketCandle candle = new MarketCandle(
                    (long) i,
                    Instant.parse("2026-01-01T00:00:00Z")
                            .plusSeconds(i),
                    close,
                    close + 2,
                    close - 2,
                    close,
                    100.0
            );

            result = calculator.calculate(candle);
        }

        assertNotNull(result);

        assertNotNull(result.ema5());
        assertNotNull(result.ema200());

        assertNotNull(result.sma5());
        assertNotNull(result.sma200());

        assertNotNull(result.rsi7());
        assertNotNull(result.rsi14());
        assertNotNull(result.rsi21());

        assertNotNull(result.adx14());
        assertNotNull(result.plusDi14());
        assertNotNull(result.minusDi14());

        assertNotNull(result.macdLine());
        assertNotNull(result.macdSignal());
        assertNotNull(result.macdHistogram());

        assertNotNull(result.vwap());
    }

    @Test
    void shouldLeaveVwapNullWhenDisabled() {

        IndicatorCalculator calculator =
                new IndicatorCalculator(false);

        MarketCandle candle = new MarketCandle(
                1L,
                Instant.parse("2026-01-01T00:00:00Z"),
                100, 101, 99, 100, 10
        );

        IndicatorValues result = calculator.calculate(candle);

        assertNull(result.vwap());
    }
}
