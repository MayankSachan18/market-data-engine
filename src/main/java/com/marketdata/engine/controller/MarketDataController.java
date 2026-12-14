
package com.marketdata.engine.controller;

import com.marketdata.engine.dto.CreateMarketDataRequest;
import com.marketdata.engine.dto.MarketDataResponse;
import com.marketdata.engine.model.Timeframe;
import com.marketdata.engine.service.MarketDataService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/market-data")
public class MarketDataController {

    private final MarketDataService marketDataService;

    public MarketDataController(MarketDataService marketDataService) {
        this.marketDataService = marketDataService;
    }

    // Save a new candle
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MarketDataResponse createMarketData(
            @Valid @RequestBody CreateMarketDataRequest request
    ) {
        return marketDataService.createMarketData(request);
    }

    // Retrieve candles by instrument, timeframe and date range
    @GetMapping
    public List<MarketDataResponse> getMarketData(
            @RequestParam Long instrumentId,
            @RequestParam Timeframe timeframe,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant startTime,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant endTime
    ) {
        return marketDataService.getMarketData(
                instrumentId,
                timeframe,
                startTime,
                endTime
        );
    }
}
