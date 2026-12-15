
package com.marketdata.engine.service;

import com.marketdata.engine.dto.BulkMarketDataRequest;
import com.marketdata.engine.dto.BulkMarketDataResponse;
import com.marketdata.engine.entity.Instrument;
import com.marketdata.engine.entity.MarketData;
import com.marketdata.engine.repository.InstrumentRepository;
import com.marketdata.engine.repository.MarketDataBulkRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class MarketDataBulkService {

    private static final int BATCH_SIZE = 1000;

    private final MarketDataBulkRepository bulkRepository;
    private final InstrumentRepository instrumentRepository;

    public MarketDataBulkService(
            MarketDataBulkRepository bulkRepository,
            InstrumentRepository instrumentRepository
    ) {
        this.bulkRepository = bulkRepository;
        this.instrumentRepository = instrumentRepository;
    }

    @Transactional
    public BulkMarketDataResponse importMarketData(
            BulkMarketDataRequest request
    ) {

        Instrument instrument = instrumentRepository
                .findById(request.getInstrumentId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Instrument not found: " + request.getInstrumentId()
                ));

        int receivedCount = request.getCandles().size();
        int insertedCount = 0;

        for (int start = 0; start < receivedCount; start += BATCH_SIZE) {

            int end = Math.min(start + BATCH_SIZE, receivedCount);

            List<MarketData> batch = new ArrayList<>();

            for (BulkMarketDataRequest.Candle candle :
                    request.getCandles().subList(start, end)) {

                if (candle.getHigh().compareTo(candle.getLow()) < 0
                        || candle.getHigh().compareTo(candle.getOpen()) < 0
                        || candle.getHigh().compareTo(candle.getClose()) < 0
                        || candle.getLow().compareTo(candle.getOpen()) > 0
                        || candle.getLow().compareTo(candle.getClose()) > 0) {

                    throw new IllegalArgumentException(
                            "Invalid OHLC values for candle: " + candle.getCandleTime()
                    );
                }

                MarketData marketData = createMarketData(request, candle, instrument);

                batch.add(marketData);
            }

            insertedCount += bulkRepository.insertBatch(batch);
        }

        int skippedCount = receivedCount - insertedCount;

        return new BulkMarketDataResponse(
                receivedCount,
                insertedCount,
                skippedCount
        );
    }

    private static MarketData createMarketData(BulkMarketDataRequest request, BulkMarketDataRequest.Candle candle, Instrument instrument) {
        MarketData marketData = new MarketData();

        marketData.setInstrument(instrument);
        marketData.setTimeframe(request.getTimeframe());
        marketData.setCandleTime(candle.getCandleTime());

        marketData.setOpen(candle.getOpen());
        marketData.setHigh(candle.getHigh());
        marketData.setLow(candle.getLow());
        marketData.setClose(candle.getClose());
        marketData.setVolume(candle.getVolume());

        marketData.setPriceType(request.getPriceType());
        marketData.setDataSource(request.getDataSource());
        return marketData;
    }
}
