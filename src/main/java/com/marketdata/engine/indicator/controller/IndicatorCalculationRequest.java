package com.marketdata.engine.indicator.controller;

import java.time.Instant;

public record IndicatorCalculationRequest(
        Long instrumentId,
        String timeframe,
        String priceType,
        Instant fromTime,
        Instant toTime
) {
}