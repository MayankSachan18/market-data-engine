
package com.marketdata.engine.controller;

import com.marketdata.engine.model.Timeframe;
import com.marketdata.engine.service.MarketDataAggregationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/aggregation")
public class MarketDataAggregationController {

    private final MarketDataAggregationService aggregationService;

    public MarketDataAggregationController(
            MarketDataAggregationService aggregationService
    ) {
        this.aggregationService = aggregationService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> aggregate(
            @RequestParam Long instrumentId,
            @RequestParam Timeframe timeframe,
            @RequestParam String priceType,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant from,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant to
    ) {

        long insertedCount = aggregationService.aggregate(
                instrumentId,
                timeframe,
                priceType,
                from,
                to
        );

        return ResponseEntity.ok(
                Map.of(
                        "status", "SUCCESS",
                        "timeframe", timeframe.name(),
                        "priceType", priceType,
                        "insertedCandles", insertedCount,
                        "dataSource", "DUKASCOPY_AGG"
                )
        );
    }
}
