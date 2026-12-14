
package com.marketdata.engine.service;

import com.marketdata.engine.dto.CreateMarketDataRequest;
import com.marketdata.engine.dto.MarketDataResponse;
import com.marketdata.engine.entity.Instrument;
import com.marketdata.engine.entity.MarketData;
import com.marketdata.engine.model.PriceType;
import com.marketdata.engine.model.Timeframe;
import com.marketdata.engine.repository.InstrumentRepository;
import com.marketdata.engine.repository.MarketDataRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class MarketDataService {

    private final MarketDataRepository marketDataRepository;
    private final InstrumentRepository instrumentRepository;

    public MarketDataService(
            MarketDataRepository marketDataRepository,
            InstrumentRepository instrumentRepository
    ) {
        this.marketDataRepository = marketDataRepository;
        this.instrumentRepository = instrumentRepository;
    }

    // Save a new market candle
    @Transactional
    public MarketDataResponse createMarketData(
            CreateMarketDataRequest request
    ) {

        Instrument instrument = instrumentRepository
                .findById(request.getInstrumentId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Instrument not found: " + request.getInstrumentId()
                ));

        boolean exists = marketDataRepository
                .existsByInstrumentIdAndTimeframeAndCandleTimeAndPriceTypeAndDataSource(
                        request.getInstrumentId(),
                        request.getTimeframe(),
                        request.getCandleTime(),
                        request.getPriceType(),
                        request.getDataSource()
                );

        if (exists) {
            throw new IllegalArgumentException(
                    "Market candle already exists for this timestamp"
            );
        }

        MarketData marketData = new MarketData();

        marketData.setInstrument(instrument);
        marketData.setTimeframe(request.getTimeframe());
        marketData.setCandleTime(request.getCandleTime());
        marketData.setOpen(request.getOpen());
        marketData.setHigh(request.getHigh());
        marketData.setLow(request.getLow());
        marketData.setClose(request.getClose());
        marketData.setVolume(request.getVolume());
        marketData.setPriceType(request.getPriceType());
        marketData.setDataSource(request.getDataSource().trim());

        MarketData savedData = marketDataRepository.save(marketData);

        return convertToResponse(savedData);
    }

    // Retrieve candles within a date range
    @Transactional(readOnly = true)
    public List<MarketDataResponse> getMarketData(
            Long instrumentId,
            Timeframe timeframe,
            Instant startTime,
            Instant endTime
    ) {

        List<MarketData> marketDataList =
                marketDataRepository
                        .findByInstrumentIdAndTimeframeAndCandleTimeBetweenOrderByCandleTimeAsc(
                                instrumentId,
                                timeframe,
                                startTime,
                                endTime
                        );

        return marketDataList.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Convert database entity into API response
    private MarketDataResponse convertToResponse(MarketData marketData) {

        return new MarketDataResponse(
                marketData.getId(),
                marketData.getInstrument().getId(),
                marketData.getInstrument().getSymbol(),
                marketData.getTimeframe(),
                marketData.getCandleTime(),
                marketData.getOpen(),
                marketData.getHigh(),
                marketData.getLow(),
                marketData.getClose(),
                marketData.getVolume(),
                marketData.getPriceType(),
                marketData.getDataSource()
        );
    }
}
