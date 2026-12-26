
package com.marketdata.engine.importer;

import com.marketdata.engine.entity.Instrument;
import com.marketdata.engine.entity.MarketData;
import com.marketdata.engine.model.PriceType;
import com.marketdata.engine.model.Timeframe;
import com.marketdata.engine.repository.InstrumentRepository;
import com.marketdata.engine.repository.MarketDataBulkRepository;
import com.marketdata.engine.repository.MarketDataImportFileRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
public class HistoricalCsvImporter {

    private static final String EXPECTED_CSV_HEADER =
            "timestamp,open,high,low,close,volume";

    private static final String DATA_SOURCE = "DUKASCOPY";

    private final InstrumentRepository instrumentRepository;
    private final MarketDataBulkRepository marketDataBulkRepository;
    private final MarketDataImportFileRepository marketDataImportFileRepository;
    private final DownloadManifestValidator downloadManifestValidator;

    @Value("${market-data.importer.directory}")
    private String importDirectory;

    @Value("${market-data.importer.batch-size}")
    private int batchSize;

    public HistoricalCsvImporter(
            InstrumentRepository instrumentRepository,
            MarketDataBulkRepository marketDataBulkRepository,
            MarketDataImportFileRepository marketDataImportFileRepository,
            DownloadManifestValidator downloadManifestValidator
    ) {
        this.instrumentRepository = instrumentRepository;
        this.marketDataBulkRepository = marketDataBulkRepository;
        this.marketDataImportFileRepository = marketDataImportFileRepository;
        this.downloadManifestValidator = downloadManifestValidator;
    }

    // Convert one CSV row into a candle object
    private CsvCandle parseCsvRow(String line) {

        String[] values = line.split(",", -1);

        if (values.length != 6) {
            throw new IllegalArgumentException(
                    "Invalid CSV row: " + line
            );
        }

        return new CsvCandle(
                Instant.ofEpochMilli(Long.parseLong(values[0].trim())),
                new BigDecimal(values[1].trim()),
                new BigDecimal(values[2].trim()),
                new BigDecimal(values[3].trim()),
                new BigDecimal(values[4].trim()),
                new BigDecimal(values[5].trim())
        );
    }

    // Convert the parsed candle into our database entity
    private MarketData toMarketData(
            CsvCandle candle,
            Instrument instrument,
            PriceType priceType
    ) {

        MarketData marketData = new MarketData();

        marketData.setInstrument(instrument);
        marketData.setTimeframe(Timeframe.S1);
        marketData.setCandleTime(candle.candleTime());

        marketData.setOpen(candle.open());
        marketData.setHigh(candle.high());
        marketData.setLow(candle.low());
        marketData.setClose(candle.close());
        marketData.setVolume(candle.volume());

        marketData.setPriceType(priceType);
        marketData.setDataSource(DATA_SOURCE);

        return marketData;
    }

    // Import one CSV file using batches
    public long importCsvFile(
            Path csvFile,
            Instrument instrument,
            PriceType priceType
    ) throws IOException {

        // Validate the CSV file against the download manifest
        DownloadManifest.DownloadEntry manifestEntry =
                downloadManifestValidator.validateFile(
                        csvFile,
                        instrument.getSymbol(),
                        priceType.name()
                );

        if (batchSize <= 0) {
            throw new IllegalStateException(
                    "Importer batch size must be greater than zero"
            );
        }

        // PASS 1: Validate the entire CSV before inserting anything
        long actualRecordCount = 0;
        int lineNumber = 0;

        try (BufferedReader reader = Files.newBufferedReader(csvFile)) {

            String line;

            while ((line = reader.readLine()) != null) {

                lineNumber++;

                // Validate CSV header
                if (lineNumber == 1) {

                    if (!EXPECTED_CSV_HEADER.equals(line.trim())) {
                        throw new IllegalArgumentException(
                                "Invalid CSV header in file: " + csvFile
                        );
                    }

                    continue;
                }

                // Ignore blank lines
                if (line.isBlank()) {
                    continue;
                }

                // Parse every row to verify its format and values
                parseCsvRow(line);

                actualRecordCount++;
            }

            // An empty file must still have its CSV header
            if (manifestEntry.recordCount() == 0) {

                if (lineNumber != 0 || Files.size(csvFile) != 0) {
                    throw new IllegalStateException(
                            "Expected an empty CSV file: " + csvFile
                    );
                }

            } else if (lineNumber == 0) {

                throw new IllegalArgumentException(
                        "CSV file is missing its header: " + csvFile
                );
            }
        }

        // Compare actual records against manifest
        if (actualRecordCount != manifestEntry.recordCount()) {
            throw new IllegalStateException(
                    "CSV record count mismatch for " + csvFile.getFileName()
                            + ". Manifest: " + manifestEntry.recordCount()
                            + ", Actual: " + actualRecordCount
            );
        }

        System.out.println(
                "CSV validation successful: " + csvFile.getFileName()
                        + " | Records: " + actualRecordCount
        );

        // PASS 2: Import validated CSV using batches
        List<MarketData> batch = new ArrayList<>(batchSize);
        long totalInsertedCount = 0;

        try (BufferedReader reader = Files.newBufferedReader(csvFile)) {

            String line;

            // Skip header
            reader.readLine();

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                CsvCandle candle = parseCsvRow(line);

                MarketData marketData = toMarketData(
                        candle,
                        instrument,
                        priceType
                );

                batch.add(marketData);

                // Insert batch when it reaches configured size
                if (batch.size() >= batchSize) {

                    totalInsertedCount += marketDataBulkRepository.insertBatch(batch);

                    batch.clear();
                }
            }

            // Insert remaining records
            if (!batch.isEmpty()) {
                totalInsertedCount += marketDataBulkRepository.insertBatch(batch);
            }
        }

        return totalInsertedCount;
    }


    public ImportResult importSingleFile(
            String instrumentSymbol,
            PriceType priceType,
            LocalDate date
    ) throws IOException {

        Instrument instrument = instrumentRepository
                .findBySymbol(instrumentSymbol)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Instrument not found: " + instrumentSymbol
                ));

        String normalizedSymbol = instrumentSymbol.toLowerCase();
        String normalizedPriceType = priceType.name().toLowerCase();

        String fileName = normalizedSymbol
                + "-s1-"
                + normalizedPriceType
                + "-"
                + date
                + "-"
                + date.plusDays(1)
                + ".csv";

        Path csvFile = Path.of(importDirectory)
                .resolve("s1")
                .resolve(normalizedPriceType)
                .resolve(fileName);

        String timeframe = Timeframe.S1.name();

        boolean claimed = marketDataImportFileRepository.markInProgress(
                instrument.getId(),
                timeframe,
                priceType.name(),
                DATA_SOURCE,
                fileName
        );

        if (!claimed) {
            throw new IllegalStateException(
                    "File is already completed or currently being imported: " + fileName
            );
        }

        try {

            long recordsInserted = importCsvFile(
                    csvFile,
                    instrument,
                    priceType
            );

            long recordsInDatabase = marketDataBulkRepository.countRecordsForDay(
                    instrument.getId(),
                    timeframe,
                    priceType.name(),
                    DATA_SOURCE,
                    date
            );

            marketDataImportFileRepository.markCompleted(
                    instrument.getId(),
                    timeframe,
                    priceType.name(),
                    DATA_SOURCE,
                    fileName,
                    recordsInserted,
                    recordsInDatabase
            );

            return new ImportResult(
                    recordsInserted,
                    recordsInDatabase
            );

        } catch (Exception e) {

            marketDataImportFileRepository.markFailed(
                    instrument.getId(),
                    timeframe,
                    priceType.name(),
                    DATA_SOURCE,
                    fileName,
                    e.getMessage() != null
                            ? e.getMessage()
                            : e.getClass().getSimpleName()
            );

            if (e instanceof IOException ioException) {
                throw ioException;
            }

            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            throw new IOException(
                    "Failed to import file: " + fileName,
                    e
            );
        }
    }

    // Import all available BID and ASK CSV files
    public void importAllFiles(String instrumentSymbol) throws IOException {

        Instrument instrument = instrumentRepository
                .findBySymbol(instrumentSymbol)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Instrument not found: " + instrumentSymbol
                ));

        Path baseDirectory = Path.of(importDirectory).resolve("s1");

        long totalRecordsForProcessedFiles = 0;

        int completedFiles = 0;
        int skippedFiles = 0;
        int failedFiles = 0;

        for (PriceType priceType : PriceType.values()) {

            Path priceTypeDirectory = baseDirectory.resolve(
                    priceType.name().toLowerCase()
            );

            if (!Files.isDirectory(priceTypeDirectory)) {
                throw new IllegalStateException(
                        "Directory not found: " + priceTypeDirectory
                );
            }

            try (Stream<Path> files = Files.list(priceTypeDirectory)) {

                List<Path> csvFiles = files
                        .filter(path -> path.toString().endsWith(".csv"))
                        .sorted(Comparator.naturalOrder())
                        .toList();

                for (Path csvFile : csvFiles) {

                    String fileName = csvFile.getFileName().toString();

                    String timeframe = Timeframe.S1.name();

                    boolean alreadyCompleted =
                            marketDataImportFileRepository.isCompleted(
                                    instrument.getId(),
                                    timeframe,
                                    priceType.name(),
                                    DATA_SOURCE,
                                    fileName
                            );

                    // Skip files that have already completed
                    if (alreadyCompleted) {

                        skippedFiles++;

                        System.out.println(
                                "Skipping completed file: " + fileName
                        );

                        continue;
                    }

                    System.out.println(
                            "Importing " + priceType + ": " + fileName
                    );

                    try {

                        // Mark file as currently importing
                        // Claim the file before importing
                        boolean claimed = marketDataImportFileRepository.markInProgress(
                                instrument.getId(),
                                timeframe,
                                priceType.name(),
                                DATA_SOURCE,
                                fileName
                        );

                        if (!claimed) {

                            skippedFiles++;

                            System.out.println(
                                    "Skipping file already claimed by another process: " + fileName
                            );

                            continue;
                        }

                        // Import the CSV file
                        long recordsInserted = importCsvFile(
                                csvFile,
                                instrument,
                                priceType
                        );

                        // Extract the date from the filename
                        String[] fileNameParts = fileName.split("-");
                        LocalDate fileDate = LocalDate.parse(
                                fileNameParts[3] + "-" +
                                        fileNameParts[4] + "-" +
                                        fileNameParts[5]
                        );

                        // Count all records stored for this day
                        long recordsInDatabase = marketDataBulkRepository.countRecordsForDay(
                                instrument.getId(),
                                timeframe,
                                priceType.name(),
                                DATA_SOURCE,
                                fileDate
                        );

                        // Mark file as completed
                        marketDataImportFileRepository.markCompleted(
                                instrument.getId(),
                                timeframe,
                                priceType.name(),
                                DATA_SOURCE,
                                fileName,
                                recordsInserted,
                                recordsInDatabase
                        );

                        totalRecordsForProcessedFiles += recordsInDatabase;
                        completedFiles++;

                        System.out.println(
                                "Completed: " + fileName
                                        + " | Database records for day: "
                                        + recordsInDatabase
                        );

                    } catch (Exception e) {

                        failedFiles++;

                        marketDataImportFileRepository.markFailed(
                                instrument.getId(),
                                timeframe,
                                priceType.name(),
                                DATA_SOURCE,
                                fileName,
                                e.getMessage() != null
                                        ? e.getMessage()
                                        : e.getClass().getSimpleName()
                        );

                        System.err.println(
                                "Failed: " + fileName
                                        + " | Error: " + e.getMessage()
                        );

                        if (e instanceof IOException ioException) {
                            throw ioException;
                        }

                        if (e instanceof RuntimeException runtimeException) {
                            throw runtimeException;
                        }

                        throw new IOException(
                                "Failed to import file: " + fileName,
                                e
                        );
                    }
                }
            }
        }

        // Final import summary
        System.out.println("\n========== IMPORT SUMMARY ==========");
        System.out.println("Completed files: " + completedFiles);
        System.out.println("Skipped files: " + skippedFiles);
        System.out.println("Failed files: " + failedFiles);

        System.out.println(
                "Total database records counted for processed files: "
                        + totalRecordsForProcessedFiles
        );

        System.out.println("====================================");
    }

    public record ImportResult(
            long recordsInserted,
            long recordsInDatabase
    ) {
    }

    // Represents one parsed CSV candle
    private record CsvCandle(
            Instant candleTime,
            BigDecimal open,
            BigDecimal high,
            BigDecimal low,
            BigDecimal close,
            BigDecimal volume
    ) {
    }
}
