
package com.marketdata.engine.repository;

import com.marketdata.engine.entity.MarketData;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class MarketDataBulkRepository {

    private static final int BATCH_SIZE = 1000;
    private static final int COLUMN_COUNT = 10;

    private final JdbcTemplate jdbcTemplate;

    public MarketDataBulkRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long insertBatch(List<MarketData> marketDataList) {

        if (marketDataList == null || marketDataList.isEmpty()) {
            return 0;
        }

        long insertedCount = 0;

        for (int start = 0; start < marketDataList.size(); start += BATCH_SIZE) {

            int end = Math.min(start + BATCH_SIZE, marketDataList.size());

            List<MarketData> batch =
                    marketDataList.subList(start, end);

            String placeholders = String.join(
                    ", ",
                    java.util.Collections.nCopies(
                            batch.size(),
                            "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    )
            );

            String sql = """
                    INSERT INTO market_data (
                        instrument_id,
                        timeframe,
                        candle_time,
                        open,
                        high,
                        low,
                        close,
                        volume,
                        price_type,
                        data_source
                    )
                    VALUES %s
                    ON CONFLICT (
                        instrument_id,
                        timeframe,
                        candle_time,
                        price_type,
                        data_source
                    )
                    DO NOTHING
                    RETURNING 1
                    """.formatted(placeholders);

            Long insertedInBatch = jdbcTemplate.query(
                    sql,
                    ps -> setBatchParameters(ps, batch),
                    rs -> {
                        long count = 0;

                        while (rs.next()) {
                            count++;
                        }

                        return count;
                    }
            );

            insertedCount += insertedInBatch;
        }

        return insertedCount;
    }

    private void setBatchParameters(
            PreparedStatement ps,
            List<MarketData> batch
    ) throws java.sql.SQLException {

        int parameterIndex = 1;

        for (MarketData marketData : batch) {

            ps.setLong(
                    parameterIndex++,
                    marketData.getInstrument().getId()
            );

            ps.setString(
                    parameterIndex++,
                    marketData.getTimeframe().name()
            );

            ps.setObject(
                    parameterIndex++,
                    marketData.getCandleTime().atOffset(ZoneOffset.UTC)
            );

            ps.setBigDecimal(parameterIndex++, marketData.getOpen());
            ps.setBigDecimal(parameterIndex++, marketData.getHigh());
            ps.setBigDecimal(parameterIndex++, marketData.getLow());
            ps.setBigDecimal(parameterIndex++, marketData.getClose());
            ps.setBigDecimal(parameterIndex++, marketData.getVolume());

            ps.setString(
                    parameterIndex++,
                    marketData.getPriceType().name()
            );

            ps.setString(
                    parameterIndex++,
                    marketData.getDataSource()
            );
        }
    }

    public long countRecordsForDay(
            Long instrumentId,
            String timeframe,
            String priceType,
            String dataSource,
            LocalDate date
    ) {

        String sql = """
                SELECT COUNT(*)
                FROM market_data
                WHERE instrument_id = ?
                  AND timeframe = ?
                  AND price_type = ?
                  AND data_source = ?
                  AND candle_time >= ?
                  AND candle_time < ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                Long.class,
                instrumentId,
                timeframe,
                priceType,
                dataSource,
                date.atStartOfDay().atOffset(ZoneOffset.UTC),
                date.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC)
        );
    }
}
