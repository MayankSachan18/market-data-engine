
package com.marketdata.engine.controller;

import com.marketdata.engine.importer.DownloadManifestPreflightValidator;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/import/historical")
public class HistoricalPreflightController {

    private final DownloadManifestPreflightValidator preflightValidator;

    public HistoricalPreflightController(
            DownloadManifestPreflightValidator preflightValidator
    ) {
        this.preflightValidator = preflightValidator;
    }

    @PostMapping("/preflight")
    public Map<String, Object> runPreflight() throws IOException {

        preflightValidator.validateAllFiles();

        return Map.of(
                "status", "SUCCESS",
                "message", "All historical CSV files passed preflight validation."
        );
    }
}
