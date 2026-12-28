
package com.marketdata.engine.indicator.calculation;

import com.marketdata.engine.indicator.model.IndicatorValues;
import com.marketdata.engine.indicator.model.MarketCandle;

public class IndicatorCalculator {

    private final MovingAverageCalculator[] emas = {
            new MovingAverageCalculator(5),
            new MovingAverageCalculator(9),
            new MovingAverageCalculator(20),
            new MovingAverageCalculator(21),
            new MovingAverageCalculator(50),
            new MovingAverageCalculator(100),
            new MovingAverageCalculator(200)
    };

    private final MovingAverageCalculator[] smas = {
            new MovingAverageCalculator(5),
            new MovingAverageCalculator(9),
            new MovingAverageCalculator(20),
            new MovingAverageCalculator(21),
            new MovingAverageCalculator(50),
            new MovingAverageCalculator(100),
            new MovingAverageCalculator(200)
    };

    private final RsiCalculator[] rsis = {
            new RsiCalculator(7),
            new RsiCalculator(14),
            new RsiCalculator(21)
    };

    private final AdxCalculator adx = new AdxCalculator(14);

    private final MacdCalculator macd = new MacdCalculator();

    private final VwapCalculator vwap = new VwapCalculator();

    private final boolean vwapEnabled;

    public IndicatorCalculator(boolean vwapEnabled) {
        this.vwapEnabled = vwapEnabled;
    }

    public IndicatorValues calculate(MarketCandle candle) {

        double close = candle.close();

        Double[] emaValues = new Double[emas.length];
        Double[] smaValues = new Double[smas.length];

        for (int i = 0; i < emas.length; i++) {
            emaValues[i] = emas[i].calculateEma(close);
            smaValues[i] = smas[i].calculateSma(close);
        }

        Double rsi7 = rsis[0].calculate(close);
        Double rsi14 = rsis[1].calculate(close);
        Double rsi21 = rsis[2].calculate(close);

        AdxCalculator.Result adxResult =
                adx.calculate(candle.high(), candle.low(), close);

        MacdCalculator.Result macdResult =
                macd.calculate(close);

        Double vwapValue = vwapEnabled
                ? vwap.calculate(
                candle.candleTime(),
                candle.high(),
                candle.low(),
                close,
                candle.volume()
        )
                : null;

        return new IndicatorValues(
                emaValues[0], emaValues[1], emaValues[2],
                emaValues[3], emaValues[4], emaValues[5],
                emaValues[6],

                smaValues[0], smaValues[1], smaValues[2],
                smaValues[3], smaValues[4], smaValues[5],
                smaValues[6],

                rsi7, rsi14, rsi21,

                adxResult.adx(),
                adxResult.plusDi(),
                adxResult.minusDi(),

                macdResult.macdLine(),
                macdResult.signalLine(),
                macdResult.histogram(),

                vwapValue
        );
    }
}
