
package com.marketdata.engine.importer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class DownloadManifestPreflightValidator {

    private static final String EXPECTED_INSTRUMENT = "xauusd";
    private static final String EXPECTED_TIMEFRAME = "s1";

    private final DownloadManifestReader manifestReader;

    @Value("${market-data.importer.directory}")
    private String importDirectory;

    public DownloadManifestPreflightValidator(
            DownloadManifestReader manifestReader
    ) {
        this.manifestReader = manifestReader;
    }

    public void validateAllFiles() throws IOException {

        DownloadManifest manifest = manifestReader.readManifest();

        if (manifest == null) {
            throw new IllegalStateException("Manifest is empty.");
        }

        if (!EXPECTED_INSTRUMENT.equalsIgnoreCase(manifest.instrument())) {
            throw new IllegalStateException("Unexpected instrument.");
        }

        if (!EXPECTED_TIMEFRAME.equalsIgnoreCase(manifest.timeframe())) {
            throw new IllegalStateException("Unexpected timeframe.");
        }

        Map<String, DownloadManifest.DownloadEntry> downloads =
                manifest.downloads();

        if (downloads == null || downloads.isEmpty()) {
            throw new IllegalStateException("Manifest downloads are missing.");
        }

        Path root = Path.of(importDirectory)
                .toAbsolutePath()
                .normalize();

        Set<String> expectedFiles = new HashSet<>();

        long totalRecords = 0;
        int dataFiles = 0;
        int emptyFiles = 0;

        for (Map.Entry<String, DownloadManifest.DownloadEntry> item
                : downloads.entrySet()) {

            String manifestKey = item.getKey();
            DownloadManifest.DownloadEntry entry = item.getValue();

            if (entry == null) {
                throw new IllegalStateException(
                        "Empty manifest entry: " + manifestKey
                );
            }

            String priceType = entry.priceType().toLowerCase(Locale.ROOT);

            if (!priceType.equals("bid") && !priceType.equals("ask")) {
                throw new IllegalStateException(
                        "Invalid price type: " + manifestKey
                );
            }

            LocalDate date = LocalDate.parse(entry.date());

            String expectedKey = priceType + ":" + date;

            if (!expectedKey.equals(manifestKey)) {
                throw new IllegalStateException(
                        "Manifest key mismatch: " + manifestKey
                );
            }

            String fileName = EXPECTED_INSTRUMENT + "-"
                    + EXPECTED_TIMEFRAME + "-"
                    + priceType + "-"
                    + date + "-"
                    + date.plusDays(1) + ".csv";

            String expectedManifestPath = "data/s1/"
                    + priceType + "/" + fileName;

            if (!expectedManifestPath.equals(entry.file())) {
                throw new IllegalStateException(
                        "Manifest file path mismatch: " + manifestKey
                );
            }

            Path csvFile = root.resolve("s1")
                    .resolve(priceType)
                    .resolve(fileName)
                    .normalize();

            if (!csvFile.startsWith(root)) {
                throw new IllegalStateException(
                        "Invalid file path: " + fileName
                );
            }

            if (!expectedFiles.add(csvFile.toString())) {
                throw new IllegalStateException(
                        "Duplicate file in manifest: " + fileName
                );
            }

            if (!Files.isRegularFile(csvFile)) {
                throw new IOException(
                        "Missing CSV file: " + csvFile
                );
            }

            long actualSize = Files.size(csvFile);

            if (entry.attempt() <= 0
                    || entry.recordCount() < 0
                    || entry.fileSize() < 0) {
                throw new IllegalStateException(
                        "Invalid manifest metadata: " + fileName
                );
            }

            if ("SUCCESS_DATA".equals(entry.status())) {

                if (actualSize == 0
                        || entry.recordCount() <= 0
                        || actualSize != entry.fileSize()) {
                    throw new IllegalStateException(
                            "Data file validation failed: " + fileName
                    );
                }

                totalRecords += entry.recordCount();
                dataFiles++;

            } else if ("SUCCESS_EMPTY".equals(entry.status())) {

                if (actualSize != 0
                        || entry.recordCount() != 0
                        || entry.fileSize() != 0) {
                    throw new IllegalStateException(
                            "Empty file validation failed: " + fileName
                    );
                }

                emptyFiles++;

            } else {
                throw new IllegalStateException(
                        "Unsuccessful download entry: " + fileName
                );
            }
        }


        Set<String> actualFiles = new HashSet<>();

        for (String priceType : Set.of("bid", "ask")) {

            Path directory = root.resolve("s1").resolve(priceType);

            if (!Files.isDirectory(directory)) {
                throw new IOException(
                        "Missing data directory: " + directory
                );
            }

            try (var paths = Files.list(directory)) {

                paths.filter(path ->
                                path.getFileName().toString().endsWith(".csv"))
                        .forEach(path ->
                                actualFiles.add(
                                        path.toAbsolutePath().normalize().toString()
                                ));
            }
        }

        Set<String> missingFiles = new HashSet<>(expectedFiles);
        missingFiles.removeAll(actualFiles);

        Set<String> unexpectedFiles = new HashSet<>(actualFiles);
        unexpectedFiles.removeAll(expectedFiles);

        if (!missingFiles.isEmpty()) {
            throw new IllegalStateException(
                    "CSV files missing from folders: " + missingFiles.size()
            );
        }

        if (!unexpectedFiles.isEmpty()) {
            throw new IllegalStateException(
                    "CSV files missing from manifest: " + unexpectedFiles.size()
            );
        }

        System.out.println("====================================");
        System.out.println("DUKASCOPY PREFLIGHT VALIDATION");
        System.out.println("====================================");
        System.out.println("Manifest entries: " + downloads.size());
        System.out.println("Data files: " + dataFiles);
        System.out.println("Empty files: " + emptyFiles);
        System.out.println("Total expected candles: " + totalRecords);
        System.out.println("====================================");
    }
}
