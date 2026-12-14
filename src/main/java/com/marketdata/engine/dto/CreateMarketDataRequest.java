
package com.marketdata.engine.dto;

import com.marketdata.engine.model.PriceType;
import com.marketdata.engine.model.Timeframe;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public class CreateMarketDataRequest {

    @NotNull
    private Long instrumentId;

    @NotNull
    private Timeframe timeframe;

    @NotNull
    private Instant candleTime;

    @NotNull
    @DecimalMin("0.00000001")
    private BigDecimal open;

    @NotNull
    @DecimalMin("0.00000001")
    private BigDecimal high;

    @NotNull
    @DecimalMin("0.00000001")
    private BigDecimal low;

    @NotNull
    @DecimalMin("0.00000001")
    private BigDecimal close;

    @DecimalMin("0.0")
    private BigDecimal volume;

    @NotNull
    private PriceType priceType;

    public Long getInstrumentId() {
        return instrumentId;
    }

    public void setInstrumentId(Long instrumentId) {
        this.instrumentId = instrumentId;
    }

    public Timeframe getTimeframe() {
        return timeframe;
    }

    public void setTimeframe(Timeframe timeframe) {
        this.timeframe = timeframe;
    }

    public Instant getCandleTime() {
        return candleTime;
    }

    public void setCandleTime(Instant candleTime) {
        this.candleTime = candleTime;
    }

    public BigDecimal getOpen() {
        return open;
    }

    public void setOpen(BigDecimal open) {
        this.open = open;
    }

    public BigDecimal getHigh() {
        return high;
    }

    public void setHigh(BigDecimal high) {
        this.high = high;
    }

    public BigDecimal getLow() {
        return low;
    }

    public void setLow(BigDecimal low) {
        this.low = low;
    }

    public BigDecimal getClose() {
        return close;
    }

    public void setClose(BigDecimal close) {
        this.close = close;
    }

    public BigDecimal getVolume() {
        return volume;
    }

    public void setVolume(BigDecimal volume) {
        this.volume = volume;
    }

    public PriceType getPriceType() {
        return priceType;
    }

    public void setPriceType(PriceType priceType) {
        this.priceType = priceType;
    }

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    @NotBlank
    @Size(max = 30)
    private String dataSource;

}
