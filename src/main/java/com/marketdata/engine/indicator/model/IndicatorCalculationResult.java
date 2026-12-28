package com.marketdata.engine.indicator.model;

public record IndicatorCalculationResult(
        long runId,
        long candlesProcessed
) {
}