
package com.marketdata.engine.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MarketDataImportFileRepository {

    private final JdbcTemplate jdbcTemplate;

    public MarketDataImportFileRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean isCompleted(
            Long instrumentId,
            String timeframe,
            String priceType,
            String dataSource,
            String fileName
    ) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM market_data_import_files
                    WHERE instrument_id = ?
                      AND timeframe = ?
                      AND price_type = ?
                      AND data_source = ?
                      AND file_name = ?
                      AND status = 'COMPLETED'
                )
                """;

        Boolean completed = jdbcTemplate.queryForObject(
                sql,
                Boolean.class,
                instrumentId,
                timeframe,
                priceType,
                dataSource,
                fileName
        );

        return Boolean.TRUE.equals(completed);
    }

    public boolean markInProgress(
            Long instrumentId,
            String timeframe,
            String priceType,
            String dataSource,
            String fileName
    ) {
        String sql = """
            INSERT INTO market_data_import_files (
                instrument_id,
                timeframe,
                price_type,
                data_source,
                file_name,
                status,
                started_at,
                updated_at
            )
            VALUES (?, ?, ?, ?, ?, 'IN_PROGRESS', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (
                instrument_id,
                timeframe,
                price_type,
                data_source,
                file_name
            )
            DO UPDATE SET
                status = 'IN_PROGRESS',
                started_at = CURRENT_TIMESTAMP,
                completed_at = NULL,
                last_error = NULL,
                updated_at = CURRENT_TIMESTAMP
            WHERE market_data_import_files.status = 'FAILED'
            RETURNING id
            """;

        List<Long> claimedRows = jdbcTemplate.queryForList(
                sql,
                Long.class,
                instrumentId,
                timeframe,
                priceType,
                dataSource,
                fileName
        );

        return !claimedRows.isEmpty();
    }

    public void markCompleted(
            Long instrumentId,
            String timeframe,
            String priceType,
            String dataSource,
            String fileName,
            long recordsInserted,
            long recordsInDatabase
    ) {
        String sql = """
            UPDATE market_data_import_files
            SET status = 'COMPLETED',
                records_inserted = ?,
                records_in_database = ?,
                completed_at = CURRENT_TIMESTAMP,
                updated_at = CURRENT_TIMESTAMP,
                last_error = NULL
            WHERE instrument_id = ?
              AND timeframe = ?
              AND price_type = ?
              AND data_source = ?
              AND file_name = ?
            """;

        jdbcTemplate.update(
                sql,
                recordsInserted,
                recordsInDatabase,
                instrumentId,
                timeframe,
                priceType,
                dataSource,
                fileName
        );
    }

    public void markFailed(
            Long instrumentId,
            String timeframe,
            String priceType,
            String dataSource,
            String fileName,
            String errorMessage
    ) {
        String sql = """
                UPDATE market_data_import_files
                SET status = 'FAILED',
                    updated_at = CURRENT_TIMESTAMP,
                    last_error = ?
                WHERE instrument_id = ?
                  AND timeframe = ?
                  AND price_type = ?
                  AND data_source = ?
                  AND file_name = ?
                """;

        jdbcTemplate.update(
                sql,
                errorMessage,
                instrumentId,
                timeframe,
                priceType,
                dataSource,
                fileName
        );
    }
}
