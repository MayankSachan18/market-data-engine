
package com.marketdata.engine.repository;

import com.marketdata.engine.entity.MarketData;
import com.marketdata.engine.model.Timeframe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface MarketDataRepository
        extends JpaRepository<MarketData, Long> {

    // Retrieve all candles for an instrument and timeframe
    List<MarketData> findByInstrumentIdAndTimeframeOrderByCandleTimeAsc(
            Long instrumentId,
            Timeframe timeframe
    );

    // Retrieve candles within a date range
    List<MarketData> findByInstrumentIdAndTimeframeAndCandleTimeBetweenOrderByCandleTimeAsc(
            Long instrumentId,
            Timeframe timeframe,
            Instant startTime,
            Instant endTime
    );

    // Check whether a candle already exists
    boolean existsByInstrumentIdAndTimeframeAndCandleTimeAndPriceTypeAndDataSource(
            Long instrumentId,
            Timeframe timeframe,
            Instant candleTime,
            com.marketdata.engine.model.PriceType priceType,
            String dataSource
    );
}
