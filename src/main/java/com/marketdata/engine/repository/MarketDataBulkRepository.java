
package com.marketdata.engine.repository;

import com.marketdata.engine.entity.MarketData;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;

@Repository
public class MarketDataBulkRepository {

    private final JdbcTemplate jdbcTemplate;

    public MarketDataBulkRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int insertBatch(List<MarketData> marketDataList) {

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
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (
                    instrument_id,
                    timeframe,
                    candle_time,
                    price_type,
                    data_source
                )
                DO NOTHING
                """;

        int[][] results = jdbcTemplate.batchUpdate(
                sql,
                marketDataList,
                1000,
                (ps, marketData) -> {

                    ps.setLong(
                            1,
                            marketData.getInstrument().getId()
                    );

                    ps.setString(
                            2,
                            marketData.getTimeframe().name()
                    );

                    ps.setTimestamp(
                            3,
                            Timestamp.from(marketData.getCandleTime())
                    );

                    ps.setBigDecimal(4, marketData.getOpen());
                    ps.setBigDecimal(5, marketData.getHigh());
                    ps.setBigDecimal(6, marketData.getLow());
                    ps.setBigDecimal(7, marketData.getClose());
                    ps.setBigDecimal(8, marketData.getVolume());

                    ps.setString(
                            9,
                            marketData.getPriceType().name()
                    );

                    ps.setString(
                            10,
                            marketData.getDataSource()
                    );
                }
        );

        int insertedCount = 0;

        for (int[] batchResult : results) {
            for (int result : batchResult) {

                if (result > 0) {
                    insertedCount++;
                }
            }
        }

        return insertedCount;
    }
}
