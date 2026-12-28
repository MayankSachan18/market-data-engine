
package com.marketdata.engine.indicator.calculation;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public class VwapCalculator {

    private LocalDate currentSession;

    private double cumulativePriceVolume;
    private double cumulativeVolume;

    public Double calculate(
            Instant candleTime,
            double high,
            double low,
            double close,
            double volume
    ) {

        if (candleTime == null) {
            throw new IllegalArgumentException("Candle time cannot be null");
        }

        if (!Double.isFinite(high)
                || !Double.isFinite(low)
                || !Double.isFinite(close)
                || !Double.isFinite(volume)
                || high < low
                || close < low
                || close > high
                || volume < 0) {
            throw new IllegalArgumentException("Invalid candle values");
        }

        LocalDate session = candleTime
                .atZone(ZoneOffset.UTC)
                .toLocalDate();

        if (!session.equals(currentSession)) {
            currentSession = session;
            cumulativePriceVolume = 0.0;
            cumulativeVolume = 0.0;
        }

        double typicalPrice = (high + low + close) / 3.0;

        cumulativePriceVolume += typicalPrice * volume;
        cumulativeVolume += volume;

        if (cumulativeVolume == 0.0) {
            return null;
        }

        return cumulativePriceVolume / cumulativeVolume;
    }

    public void reset() {
        currentSession = null;
        cumulativePriceVolume = 0.0;
        cumulativeVolume = 0.0;
    }
}
