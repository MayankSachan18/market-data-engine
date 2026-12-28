
package com.marketdata.engine.indicator.calculation;

public class AdxCalculator {

    private final int period;

    private int changesProcessed;
    private int dxValuesProcessed;

    private double initialTrueRange;
    private double initialPlusDm;
    private double initialMinusDm;

    private double smoothedTrueRange;
    private double smoothedPlusDm;
    private double smoothedMinusDm;

    private double initialDxSum;
    private double adx;

    private Double previousHigh;
    private Double previousLow;
    private Double previousClose;

    public AdxCalculator(int period) {
        if (period <= 0) {
            throw new IllegalArgumentException("Period must be positive");
        }

        this.period = period;
    }

    public Result calculate(double high, double low, double close) {

        if (!Double.isFinite(high)
                || !Double.isFinite(low)
                || !Double.isFinite(close)
                || high < low
                || close < low
                || close > high) {
            throw new IllegalArgumentException("Invalid OHLC values");
        }

        if (previousClose == null) {
            previousHigh = high;
            previousLow = low;
            previousClose = close;

            return new Result(null, null, null);
        }

        double upwardMove = high - previousHigh;
        double downwardMove = previousLow - low;

        double plusDm = upwardMove > downwardMove && upwardMove > 0
                ? upwardMove : 0.0;

        double minusDm = downwardMove > upwardMove && downwardMove > 0
                ? downwardMove : 0.0;

        double trueRange = Math.max(
                high - low,
                Math.max(
                        Math.abs(high - previousClose),
                        Math.abs(low - previousClose)
                )
        );

        previousHigh = high;
        previousLow = low;
        previousClose = close;

        if (changesProcessed < period) {

            initialTrueRange += trueRange;
            initialPlusDm += plusDm;
            initialMinusDm += minusDm;

            changesProcessed++;

            if (changesProcessed < period) {
                return new Result(null, null, null);
            }

            smoothedTrueRange = initialTrueRange;
            smoothedPlusDm = initialPlusDm;
            smoothedMinusDm = initialMinusDm;

        } else {

            smoothedTrueRange =
                    smoothedTrueRange - smoothedTrueRange / period
                            + trueRange;

            smoothedPlusDm =
                    smoothedPlusDm - smoothedPlusDm / period
                            + plusDm;

            smoothedMinusDm =
                    smoothedMinusDm - smoothedMinusDm / period
                            + minusDm;
        }

        double plusDi = smoothedTrueRange == 0
                ? 0.0
                : 100.0 * smoothedPlusDm / smoothedTrueRange;

        double minusDi = smoothedTrueRange == 0
                ? 0.0
                : 100.0 * smoothedMinusDm / smoothedTrueRange;

        double diSum = plusDi + minusDi;

        double dx = diSum == 0
                ? 0.0
                : 100.0 * Math.abs(plusDi - minusDi) / diSum;

        if (dxValuesProcessed < period) {

            initialDxSum += dx;
            dxValuesProcessed++;

            if (dxValuesProcessed == period) {
                adx = initialDxSum / period;
                return new Result(adx, plusDi, minusDi);
            }

            return new Result(null, plusDi, minusDi);
        }

        adx = ((adx * (period - 1)) + dx) / period;

        return new Result(adx, plusDi, minusDi);
    }

    public record Result(
            Double adx,
            Double plusDi,
            Double minusDi
    ) {
    }
}
