
package com.marketdata.engine.controller;

import com.marketdata.engine.importer.HistoricalCsvImporter;
import com.marketdata.engine.model.PriceType;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/import/historical")
public class HistoricalImportController {

    private final HistoricalCsvImporter historicalCsvImporter;

    public HistoricalImportController(
            HistoricalCsvImporter historicalCsvImporter
    ) {
        this.historicalCsvImporter = historicalCsvImporter;
    }

    @PostMapping("/{instrumentSymbol}/single")
    public Map<String, Object> importSingleFile(
            @PathVariable String instrumentSymbol,
            @RequestParam PriceType priceType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) throws IOException {

        HistoricalCsvImporter.ImportResult result =
                historicalCsvImporter.importSingleFile(
                        instrumentSymbol,
                        priceType,
                        date
                );

        return Map.of(
                "instrument", instrumentSymbol,
                "timeframe", "S1",
                "priceType", priceType.name(),
                "date", date.toString(),
                "recordsInserted", result.recordsInserted(),
                "recordsInDatabase", result.recordsInDatabase(),
                "status", "COMPLETED"
        );
    }

    @PostMapping("/{instrumentSymbol}/all")
    public Map<String, Object> importAllFiles(
            @PathVariable String instrumentSymbol
    ) throws IOException {

        historicalCsvImporter.importAllFiles(instrumentSymbol);

        return Map.of(
                "instrument", instrumentSymbol,
                "timeframe", "S1",
                "dataSource", "DUKASCOPY",
                "status", "COMPLETED"
        );
    }
}
