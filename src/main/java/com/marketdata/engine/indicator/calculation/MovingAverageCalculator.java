
package com.marketdata.engine.indicator.calculation;

import java.util.ArrayDeque;
import java.util.Deque;

public class MovingAverageCalculator {

    private final int period;

    private final Deque<Double> values = new ArrayDeque<>();

    private double sum;
    private Double ema;

    public MovingAverageCalculator(int period) {
        if (period <= 0) {
            throw new IllegalArgumentException("Period must be positive");
        }

        this.period = period;
    }

    public Double calculateSma(double price) {

        validatePrice(price);

        values.addLast(price);
        sum += price;

        if (values.size() > period) {
            sum -= values.removeFirst();
        }

        if (values.size() < period) {
            return null;
        }

        return sum / period;
    }

    public Double calculateEma(double price) {

        validatePrice(price);

        if (ema == null) {

            values.addLast(price);

            if (values.size() < period) {
                return null;
            }

            double initialSum = 0.0;

            for (double value : values) {
                initialSum += value;
            }

            ema = initialSum / period;

            values.clear();

            return ema;
        }

        double multiplier = 2.0 / (period + 1);

        ema = (price - ema) * multiplier + ema;

        return ema;
    }

    private void validatePrice(double price) {
        if (!Double.isFinite(price)) {
            throw new IllegalArgumentException("Price must be finite");
        }
    }
}
