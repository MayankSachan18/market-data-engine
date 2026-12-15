
package com.marketdata.engine.dto;

import com.marketdata.engine.model.PriceType;
import com.marketdata.engine.model.Timeframe;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class BulkMarketDataRequest {

    @NotNull(message = "Instrument ID is required")
    private Long instrumentId;

    @NotNull(message = "Timeframe is required")
    private Timeframe timeframe;

    @NotNull(message = "Price type is required")
    private PriceType priceType;

    @NotBlank(message = "Data source is required")
    @Size(max = 30, message = "Data source cannot exceed 30 characters")
    private String dataSource;

    @NotEmpty(message = "At least one candle is required")
    @Valid
    private List<Candle> candles;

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

    public List<Candle> getCandles() {
        return candles;
    }

    public void setCandles(List<Candle> candles) {
        this.candles = candles;
    }

    public static class Candle {

        @NotNull(message = "Candle time is required")
        private Instant candleTime;

        @NotNull(message = "Open price is required")
        @DecimalMin(value = "0.00000001", message = "Open price must be positive")
        private BigDecimal open;

        @NotNull(message = "High price is required")
        @DecimalMin(value = "0.00000001", message = "High price must be positive")
        private BigDecimal high;

        @NotNull(message = "Low price is required")
        @DecimalMin(value = "0.00000001", message = "Low price must be positive")
        private BigDecimal low;

        @NotNull(message = "Close price is required")
        @DecimalMin(value = "0.00000001", message = "Close price must be positive")
        private BigDecimal close;

        @DecimalMin(value = "0.0", message = "Volume cannot be negative")
        private BigDecimal volume;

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
    }
}
