
package com.marketdata.engine.controller;

import com.marketdata.engine.dto.BulkMarketDataRequest;
import com.marketdata.engine.dto.BulkMarketDataResponse;
import com.marketdata.engine.service.MarketDataBulkService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/market-data")
public class MarketDataBulkController {

    private final MarketDataBulkService bulkService;

    public MarketDataBulkController(
            MarketDataBulkService bulkService
    ) {
        this.bulkService = bulkService;
    }

    @PostMapping("/bulk")
    public ResponseEntity<BulkMarketDataResponse> importMarketData(
            @Valid @RequestBody BulkMarketDataRequest request
    ) {

        BulkMarketDataResponse response =
                bulkService.importMarketData(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
