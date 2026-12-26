
package com.marketdata.engine.importer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DownloadManifest(
        String instrument,
        String timeframe,
        String updatedAt,
        Map<String, DownloadEntry> downloads
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DownloadEntry(
            String date,
            String priceType,
            String status,
            int attempt,
            long recordCount,
            long fileSize,
            String file,
            String error,
            String updatedAt
    ) {
    }
}
