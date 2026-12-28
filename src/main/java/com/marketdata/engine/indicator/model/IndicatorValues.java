package com.marketdata.engine.indicator.model;

public record IndicatorValues(
        Double ema5,
        Double ema9,
        Double ema20,
        Double ema21,
        Double ema50,
        Double ema100,
        Double ema200,

        Double sma5,
        Double sma9,
        Double sma20,
        Double sma21,
        Double sma50,
        Double sma100,
        Double sma200,

        Double rsi7,
        Double rsi14,
        Double rsi21,

        Double adx14,
        Double plusDi14,
        Double minusDi14,

        Double macdLine,
        Double macdSignal,
        Double macdHistogram,

        Double vwap
) {
}