package com.marketdata.engine.indicator.controller;

public record PivotCalculationResponse(
        String status,
        long pivotsCalculated,
        String pivotPeriod,
        String message
) {
}