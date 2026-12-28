
package com.marketdata.engine.indicator.calculation;

public class RsiCalculator {

    private final int period;

    private int changesProcessed;

    private double initialGainSum;
    private double initialLossSum;

    private double averageGain;
    private double averageLoss;

    private Double previousClose;
    private Double rsi;

    public RsiCalculator(int period) {
        if (period <= 0) {
            throw new IllegalArgumentException("Period must be positive");
        }

        this.period = period;
    }

    public Double calculate(double close) {

        if (previousClose == null) {
            previousClose = close;
            return null;
        }

        double change = close - previousClose;

        double gain = Math.max(change, 0.0);
        double loss = Math.max(-change, 0.0);

        previousClose = close;

        if (changesProcessed < period) {

            initialGainSum += gain;
            initialLossSum += loss;

            changesProcessed++;

            if (changesProcessed < period) {
                return null;
            }

            averageGain = initialGainSum / period;
            averageLoss = initialLossSum / period;

        } else {

            averageGain =
                    ((averageGain * (period - 1)) + gain) / period;

            averageLoss =
                    ((averageLoss * (period - 1)) + loss) / period;
        }

        if (averageLoss == 0.0) {
            rsi = averageGain == 0.0 ? 50.0 : 100.0;
        } else {
            double relativeStrength = averageGain / averageLoss;
            rsi = 100.0 - (100.0 / (1.0 + relativeStrength));
        }

        return rsi;
    }
}
