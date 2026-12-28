
package com.marketdata.engine.indicator.model;

import java.time.Instant;

public record MarketCandle(
        Long marketDataId,
        Instant candleTime,
        double open,
        double high,
        double low,
        double close,
        double volume
) {
}
