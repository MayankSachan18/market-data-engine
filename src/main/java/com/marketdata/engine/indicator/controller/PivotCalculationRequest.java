package com.marketdata.engine.indicator.controller;

import java.time.Instant;

public record PivotCalculationRequest(
        Long instrumentId,
        String priceType,
        String pivotPeriod,
        Instant fromTime,
        Instant toTime
) {
}