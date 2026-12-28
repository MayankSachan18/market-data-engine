
package com.marketdata.engine.indicator.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;

@Repository
public class IndicatorRunRepository {

    private final JdbcTemplate jdbcTemplate;

    public IndicatorRunRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long startRun(
            long instrumentId,
            String timeframe,
            String priceType,
            String dataSource,
            Instant fromTime,
            Instant toTime
    ) {

        String sql = """
                INSERT INTO indicator_calculation_runs (
                    instrument_id,
                    timeframe,
                    price_type,
                    data_source,
                    calculation_version,
                    status,
                    from_time,
                    to_time,
                    candles_processed
                )
                VALUES (?, ?, ?, ?, '1.0', 'IN_PROGRESS', ?, ?, 0)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    new String[]{"id"}
            );

            ps.setLong(1, instrumentId);
            ps.setString(2, timeframe);
            ps.setString(3, priceType);
            ps.setString(4, dataSource);
            ps.setTimestamp(5, Timestamp.from(fromTime));
            ps.setTimestamp(6, Timestamp.from(toTime));

            return ps;

        }, keyHolder);

        Number key = keyHolder.getKey();

        if (key == null) {
            throw new IllegalStateException(
                    "Could not retrieve indicator calculation run ID"
            );
        }

        return key.longValue();
    }

    public void updateProgress(
            long runId,
            Instant lastProcessedCandleTime,
            long candlesProcessed
    ) {

        String sql = """
                UPDATE indicator_calculation_runs
                SET last_processed_candle_time = ?,
                    candles_processed = ?
                WHERE id = ?
                  AND status = 'IN_PROGRESS'
                """;

        jdbcTemplate.update(
                sql,
                Timestamp.from(lastProcessedCandleTime),
                candlesProcessed,
                runId
        );
    }

    public void completeRun(long runId) {

        String sql = """
                UPDATE indicator_calculation_runs
                SET status = 'COMPLETED',
                    completed_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND status = 'IN_PROGRESS'
                """;

        jdbcTemplate.update(sql, runId);
    }

    public void failRun(long runId, String errorMessage) {

        String sql = """
                UPDATE indicator_calculation_runs
                SET status = 'FAILED',
                    completed_at = CURRENT_TIMESTAMP,
                    last_error = ?
                WHERE id = ?
                  AND status = 'IN_PROGRESS'
                """;

        jdbcTemplate.update(sql, errorMessage, runId);
    }
}
