
package com.marketdata.engine.indicator.calculation;

public class MacdCalculator {

    private final MovingAverageCalculator fastEma =
            new MovingAverageCalculator(12);

    private final MovingAverageCalculator slowEma =
            new MovingAverageCalculator(26);

    private final MovingAverageCalculator signalEma =
            new MovingAverageCalculator(9);

    public Result calculate(double close) {

        Double fast = fastEma.calculateEma(close);
        Double slow = slowEma.calculateEma(close);

        if (fast == null || slow == null) {
            return new Result(null, null, null);
        }

        double macdLine = fast - slow;

        Double signal = signalEma.calculateEma(macdLine);

        if (signal == null) {
            return new Result(macdLine, null, null);
        }

        double histogram = macdLine - signal;

        return new Result(macdLine, signal, histogram);
    }

    public record Result(
            Double macdLine,
            Double signalLine,
            Double histogram
    ) {
    }
}
