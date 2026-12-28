
package com.marketdata.engine.indicator.calculation;

public class PivotPointCalculator {

    public PivotPoints calculate(
            double previousHigh,
            double previousLow,
            double previousClose
    ) {

        if (!Double.isFinite(previousHigh)
                || !Double.isFinite(previousLow)
                || !Double.isFinite(previousClose)
                || previousHigh < previousLow
                || previousClose < previousLow
                || previousClose > previousHigh) {
            throw new IllegalArgumentException("Invalid previous-period OHLC");
        }

        double pivot = (previousHigh + previousLow + previousClose) / 3.0;

        double resistance1 = (2.0 * pivot) - previousLow;
        double support1 = (2.0 * pivot) - previousHigh;

        double resistance2 = pivot + (previousHigh - previousLow);
        double support2 = pivot - (previousHigh - previousLow);

        double resistance3 = previousHigh + 2.0 * (pivot - previousLow);
        double support3 = previousLow - 2.0 * (previousHigh - pivot);

        return new PivotPoints(
                pivot,
                resistance1,
                resistance2,
                resistance3,
                support1,
                support2,
                support3
        );
    }

    public record PivotPoints(
            double pivot,
            double resistance1,
            double resistance2,
            double resistance3,
            double support1,
            double support2,
            double support3
    ) {
    }
}
