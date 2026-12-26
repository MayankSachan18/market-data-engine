
package com.marketdata.engine.importer;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;

@Component
public class DownloadManifestValidator {

    private static final String EXPECTED_INSTRUMENT = "xauusd";
    private static final String EXPECTED_TIMEFRAME = "s1";

    private final DownloadManifestReader manifestReader;

    private volatile DownloadManifest cachedManifest;

    @Value("${market-data.importer.directory}")
    private String importDirectory;

    public DownloadManifestValidator(
            DownloadManifestReader manifestReader
    ) {
        this.manifestReader = manifestReader;
    }

    public DownloadManifest.DownloadEntry validateFile(
            Path csvFile,
            String instrumentSymbol,
            String priceType
    ) throws IOException {

        DownloadManifest manifest = getManifest();

        validateManifestHeader(manifest);

        String normalizedInstrument =
                instrumentSymbol.toLowerCase(Locale.ROOT);

        String normalizedPriceType =
                priceType.toLowerCase(Locale.ROOT);

        if (!EXPECTED_INSTRUMENT.equals(normalizedInstrument)) {
            throw new IllegalArgumentException(
                    "This manifest currently supports XAUUSD only."
            );
        }

        if (!normalizedPriceType.equals("bid")
                && !normalizedPriceType.equals("ask")) {
            throw new IllegalArgumentException(
                    "Unsupported price type: " + priceType
            );
        }

        String fileName = csvFile.getFileName().toString();

        LocalDate fileDate = extractDate(fileName);

        String expectedFileName =
                normalizedInstrument + "-"
                        + EXPECTED_TIMEFRAME + "-"
                        + normalizedPriceType + "-"
                        + fileDate + "-"
                        + fileDate.plusDays(1) + ".csv";

        if (!expectedFileName.equals(fileName)) {
            throw new IllegalStateException(
                    "Unexpected CSV filename: " + fileName
            );
        }

        String manifestKey =
                normalizedPriceType + ":" + fileDate;

        Map<String, DownloadManifest.DownloadEntry> downloads =
                manifest.downloads();

        if (downloads == null) {
            throw new IllegalStateException(
                    "Manifest downloads section is missing."
            );
        }

        DownloadManifest.DownloadEntry entry =
                downloads.get(manifestKey);

        if (entry == null) {
            throw new IllegalStateException(
                    "File missing from download manifest: " + manifestKey
            );
        }

        validateManifestEntry(
                entry,
                fileName,
                fileDate,
                normalizedPriceType,
                csvFile
        );

        return entry;
    }

    private void validateManifestHeader(DownloadManifest manifest) {

        if (manifest == null) {
            throw new IllegalStateException("Manifest is empty.");
        }

        if (!EXPECTED_INSTRUMENT.equalsIgnoreCase(manifest.instrument())) {
            throw new IllegalStateException(
                    "Unexpected manifest instrument: " + manifest.instrument()
            );
        }

        if (!EXPECTED_TIMEFRAME.equalsIgnoreCase(manifest.timeframe())) {
            throw new IllegalStateException(
                    "Unexpected manifest timeframe: " + manifest.timeframe()
            );
        }
    }

    private void validateManifestEntry(
            DownloadManifest.DownloadEntry entry,
            String fileName,
            LocalDate expectedDate,
            String expectedPriceType,
            Path csvFile
    ) throws IOException {

        if (entry.date() == null
                || !expectedDate.equals(LocalDate.parse(entry.date()))) {
            throw new IllegalStateException(
                    "Manifest date mismatch for " + fileName
            );
        }

        if (!expectedPriceType.equalsIgnoreCase(entry.priceType())) {
            throw new IllegalStateException(
                    "Manifest price type mismatch for " + fileName
            );
        }

        String expectedManifestPath =
                "data/" + EXPECTED_TIMEFRAME + "/"
                        + expectedPriceType + "/" + fileName;

        if (!expectedManifestPath.equals(entry.file())) {
            throw new IllegalStateException(
                    "Manifest path mismatch for " + fileName
                            + ". Expected: " + expectedManifestPath
                            + ", Actual: " + entry.file()
            );
        }

        if (entry.recordCount() < 0 || entry.fileSize() < 0) {
            throw new IllegalStateException(
                    "Negative manifest values for " + fileName
            );
        }

        if (entry.attempt() <= 0) {
            throw new IllegalStateException(
                    "Invalid download attempt for " + fileName
            );
        }

        Path expectedDirectory = Path.of(importDirectory)
                .resolve("s1")
                .resolve(expectedPriceType)
                .toAbsolutePath()
                .normalize();

        Path actualFile = csvFile.toAbsolutePath().normalize();

        if (!expectedDirectory.equals(actualFile.getParent())) {
            throw new IllegalStateException(
                    "CSV file is in an unexpected directory: " + actualFile
            );
        }

        if (!Files.isRegularFile(actualFile)) {
            throw new IOException(
                    "CSV file does not exist or is not a regular file: "
                            + actualFile
            );
        }

        long actualFileSize = Files.size(actualFile);

        if ("SUCCESS_DATA".equals(entry.status())) {

            if (actualFileSize == 0
                    || entry.recordCount() <= 0
                    || entry.fileSize() <= 0) {
                throw new IllegalStateException(
                        "Invalid SUCCESS_DATA entry: " + fileName
                );
            }

            if (actualFileSize != entry.fileSize()) {
                throw new IllegalStateException(
                        "File size mismatch for " + fileName
                );
            }

        } else if ("SUCCESS_EMPTY".equals(entry.status())) {

            if (actualFileSize != 0
                    || entry.fileSize() != 0
                    || entry.recordCount() != 0) {
                throw new IllegalStateException(
                        "Invalid SUCCESS_EMPTY entry: " + fileName
                );
            }

        } else {

            throw new IllegalStateException(
                    "Unacceptable download status for "
                            + fileName + ": " + entry.status()
            );
        }
    }

    private LocalDate extractDate(String fileName) {

        String[] parts = fileName.split("-");

        if (parts.length != 9) {
            throw new IllegalArgumentException(
                    "Unexpected CSV filename format: " + fileName
            );
        }

        return LocalDate.parse(
                parts[3] + "-" + parts[4] + "-" + parts[5]
        );
    }

    private DownloadManifest getManifest() throws IOException {

        if (cachedManifest == null) {
            synchronized (this) {
                if (cachedManifest == null) {
                    cachedManifest = manifestReader.readManifest();
                }
            }
        }

        return cachedManifest;
    }
}
