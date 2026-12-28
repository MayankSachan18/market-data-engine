package com.marketdata.engine.indicator.controller;

public record IndicatorCalculationResponse(
        String status,
        long runId,
        long candlesProcessed,
        String message
) {
}