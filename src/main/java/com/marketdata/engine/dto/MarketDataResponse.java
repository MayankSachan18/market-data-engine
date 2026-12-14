
package com.marketdata.engine.dto;

import com.marketdata.engine.model.PriceType;
import com.marketdata.engine.model.Timeframe;

import java.math.BigDecimal;
import java.time.Instant;

public class MarketDataResponse {

    private Long id;

    private Long instrumentId;

    private String instrumentSymbol;

    private Timeframe timeframe;

    private Instant candleTime;

    private BigDecimal open;

    private BigDecimal high;

    private BigDecimal low;

    private BigDecimal close;

    private BigDecimal volume;

    private PriceType priceType;

    private String dataSource;

    public MarketDataResponse(
            Long id,
            Long instrumentId,
            String instrumentSymbol,
            Timeframe timeframe,
            Instant candleTime,
            BigDecimal open,
            BigDecimal high,
            BigDecimal low,
            BigDecimal close,
            BigDecimal volume,
            PriceType priceType,
            String dataSource
    ) {
        this.id = id;
        this.instrumentId = instrumentId;
        this.instrumentSymbol = instrumentSymbol;
        this.timeframe = timeframe;
        this.candleTime = candleTime;
        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
        this.volume = volume;
        this.priceType = priceType;
        this.dataSource = dataSource;
    }

    public Long getId() {
        return id;
    }

    public Long getInstrumentId() {
        return instrumentId;
    }

    public String getInstrumentSymbol() {
        return instrumentSymbol;
    }

    public Timeframe getTimeframe() {
        return timeframe;
    }

    public Instant getCandleTime() {
        return candleTime;
    }

    public BigDecimal getOpen() {
        return open;
    }

    public BigDecimal getHigh() {
        return high;
    }

    public BigDecimal getLow() {
        return low;
    }

    public BigDecimal getClose() {
        return close;
    }

    public BigDecimal getVolume() {
        return volume;
    }

    public PriceType getPriceType() {
        return priceType;
    }

    public String getDataSource() {
        return dataSource;
    }
}
