
package com.marketdata.engine.indicator.repository;

import com.marketdata.engine.indicator.model.IndicatorValues;
import com.marketdata.engine.indicator.model.MarketCandle;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;

@Repository
public class IndicatorCalculationRepository {

    private final JdbcTemplate jdbcTemplate;

    public IndicatorCalculationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Fetches a limited batch of candles in chronological order.
     * Uses keyset pagination to avoid loading the entire dataset.
     */
    public List<MarketCandle> fetchCandleBatch(
            long instrumentId,
            String timeframe,
            String priceType,
            String dataSource,
            Instant fromTime,
            Instant toTime,
            Instant lastCandleTime,
            Long lastCandleId,
            int batchSize
    ) {
        if (fromTime == null || toTime == null || !fromTime.isBefore(toTime)) {
            throw new IllegalArgumentException("Invalid candle time range");
        }

        if (batchSize <= 0) {
            throw new IllegalArgumentException("Batch size must be positive");
        }

        if ((lastCandleTime == null) != (lastCandleId == null)) {
            throw new IllegalArgumentException(
                    "Last candle timestamp and ID must both be provided"
            );
        }

        StringBuilder sql = new StringBuilder("""
                SELECT
                    id,
                    candle_time,
                    open,
                    high,
                    low,
                    close,
                    volume
                FROM market_data
                WHERE instrument_id = ?
                  AND timeframe = ?
                  AND price_type = ?
                  AND data_source = ?
                  AND candle_time >= ?
                  AND candle_time < ?
                """);

        if (lastCandleTime != null) {
            sql.append("""
                      AND (candle_time, id) > (?, ?)
                    """);
        }

        sql.append("""
                ORDER BY candle_time ASC, id ASC
                LIMIT ?
                """);

        return jdbcTemplate.query(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql.toString());

            int index = 1;

            ps.setLong(index++, instrumentId);
            ps.setString(index++, timeframe);
            ps.setString(index++, priceType);
            ps.setString(index++, dataSource);
            ps.setTimestamp(index++, Timestamp.from(fromTime));
            ps.setTimestamp(index++, Timestamp.from(toTime));

            if (lastCandleTime != null) {
                ps.setTimestamp(index++, Timestamp.from(lastCandleTime));
                ps.setLong(index++, lastCandleId);
            }

            ps.setInt(index, batchSize);

            return ps;

        }, (rs, rowNum) -> new MarketCandle(
                rs.getLong("id"),
                rs.getTimestamp("candle_time").toInstant(),
                rs.getDouble("open"),
                rs.getDouble("high"),
                rs.getDouble("low"),
                rs.getDouble("close"),
                rs.getDouble("volume")
        ));
    }

    /**
     * Saves or updates a batch of calculated indicator snapshots.
     */
    @Transactional
    public void saveIndicatorBatch(
            List<Long> marketDataIds,
            List<IndicatorValues> values
    ) {
        if (marketDataIds == null || values == null) {
            throw new IllegalArgumentException(
                    "Market data IDs and indicator values cannot be null"
            );
        }

        if (marketDataIds.size() != values.size()) {
            throw new IllegalArgumentException(
                    "Market data IDs and indicator values must have equal sizes"
            );
        }

        if (marketDataIds.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO market_indicator_snapshots (
                    market_data_id,
                    ema_5, ema_9, ema_20, ema_21, ema_50, ema_100, ema_200,
                    sma_5, sma_9, sma_20, sma_21, sma_50, sma_100, sma_200,
                    rsi_7, rsi_14, rsi_21,
                    adx_14, plus_di_14, minus_di_14,
                    macd_line, macd_signal, macd_histogram,
                    vwap,
                    calculation_version
                )
                VALUES (
                    ?, ?, ?, ?, ?, ?, ?, ?,
                    ?, ?, ?, ?, ?, ?, ?,
                    ?, ?, ?,
                    ?, ?, ?,
                    ?, ?, ?,
                    ?,
                    '1.0'
                )
                ON CONFLICT (market_data_id)
                DO UPDATE SET
                    ema_5 = EXCLUDED.ema_5,
                    ema_9 = EXCLUDED.ema_9,
                    ema_20 = EXCLUDED.ema_20,
                    ema_21 = EXCLUDED.ema_21,
                    ema_50 = EXCLUDED.ema_50,
                    ema_100 = EXCLUDED.ema_100,
                    ema_200 = EXCLUDED.ema_200,
                    sma_5 = EXCLUDED.sma_5,
                    sma_9 = EXCLUDED.sma_9,
                    sma_20 = EXCLUDED.sma_20,
                    sma_21 = EXCLUDED.sma_21,
                    sma_50 = EXCLUDED.sma_50,
                    sma_100 = EXCLUDED.sma_100,
                    sma_200 = EXCLUDED.sma_200,
                    rsi_7 = EXCLUDED.rsi_7,
                    rsi_14 = EXCLUDED.rsi_14,
                    rsi_21 = EXCLUDED.rsi_21,
                    adx_14 = EXCLUDED.adx_14,
                    plus_di_14 = EXCLUDED.plus_di_14,
                    minus_di_14 = EXCLUDED.minus_di_14,
                    macd_line = EXCLUDED.macd_line,
                    macd_signal = EXCLUDED.macd_signal,
                    macd_histogram = EXCLUDED.macd_histogram,
                    vwap = EXCLUDED.vwap,
                    calculation_version = EXCLUDED.calculation_version,
                    calculated_at = CURRENT_TIMESTAMP
                """;

        jdbcTemplate.batchUpdate(
                sql,
                new org.springframework.jdbc.core.BatchPreparedStatementSetter() {

                    @Override
                    public void setValues(PreparedStatement ps, int i)
                            throws java.sql.SQLException {

                        IndicatorValues v = values.get(i);

                        ps.setLong(1, marketDataIds.get(i));

                        setNullableDouble(ps, 2, v.ema5());
                        setNullableDouble(ps, 3, v.ema9());
                        setNullableDouble(ps, 4, v.ema20());
                        setNullableDouble(ps, 5, v.ema21());
                        setNullableDouble(ps, 6, v.ema50());
                        setNullableDouble(ps, 7, v.ema100());
                        setNullableDouble(ps, 8, v.ema200());

                        setNullableDouble(ps, 9, v.sma5());
                        setNullableDouble(ps, 10, v.sma9());
                        setNullableDouble(ps, 11, v.sma20());
                        setNullableDouble(ps, 12, v.sma21());
                        setNullableDouble(ps, 13, v.sma50());
                        setNullableDouble(ps, 14, v.sma100());
                        setNullableDouble(ps, 15, v.sma200());

                        setNullableDouble(ps, 16, v.rsi7());
                        setNullableDouble(ps, 17, v.rsi14());
                        setNullableDouble(ps, 18, v.rsi21());

                        setNullableDouble(ps, 19, v.adx14());
                        setNullableDouble(ps, 20, v.plusDi14());
                        setNullableDouble(ps, 21, v.minusDi14());

                        setNullableDouble(ps, 22, v.macdLine());
                        setNullableDouble(ps, 23, v.macdSignal());
                        setNullableDouble(ps, 24, v.macdHistogram());

                        setNullableDouble(ps, 25, v.vwap());
                    }

                    @Override
                    public int getBatchSize() {
                        return marketDataIds.size();
                    }
                }
        );
    }

    private void setNullableDouble(
            PreparedStatement ps,
            int index,
            Double value
    ) throws java.sql.SQLException {

        if (value == null) {
            ps.setNull(index, Types.NUMERIC);
        } else {
            ps.setBigDecimal(index, BigDecimal.valueOf(value));
        }
    }

    public MarketCandle fetchPreviousCandle(
            long instrumentId,
            String timeframe,
            String priceType,
            String dataSource,
            Instant beforeTime
    ) {
        String sql = """
            SELECT
                id,
                candle_time,
                open,
                high,
                low,
                close,
                volume
            FROM market_data
            WHERE instrument_id = ?
              AND timeframe = ?
              AND price_type = ?
              AND data_source = ?
              AND candle_time < ?
            ORDER BY candle_time DESC, id DESC
            LIMIT 1
            """;

        List<MarketCandle> candles = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new MarketCandle(
                        rs.getLong("id"),
                        rs.getTimestamp("candle_time").toInstant(),
                        rs.getDouble("open"),
                        rs.getDouble("high"),
                        rs.getDouble("low"),
                        rs.getDouble("close"),
                        rs.getDouble("volume")
                ),
                instrumentId,
                timeframe,
                priceType,
                dataSource,
                Timestamp.from(beforeTime)
        );

        return candles.isEmpty() ? null : candles.get(0);
    }
}
