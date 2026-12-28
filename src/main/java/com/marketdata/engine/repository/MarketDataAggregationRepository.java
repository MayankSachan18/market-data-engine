
package com.marketdata.engine.repository;

import com.marketdata.engine.model.Timeframe;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Objects;

@Repository
public class MarketDataAggregationRepository {

    private static final String SOURCE_TIMEFRAME = "S1";
    private static final String SOURCE_DATA = "DUKASCOPY";
    private static final String TARGET_DATA = "DUKASCOPY_AGG";

    private final JdbcTemplate jdbcTemplate;

    public MarketDataAggregationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long aggregate(
            Long instrumentId,
            Timeframe timeframe,
            String priceType,
            Instant fromInclusive,
            Instant toExclusive
    ) {

        Objects.requireNonNull(instrumentId, "instrumentId must not be null");
        Objects.requireNonNull(timeframe, "timeframe must not be null");
        Objects.requireNonNull(priceType, "priceType must not be null");
        Objects.requireNonNull(fromInclusive, "fromInclusive must not be null");
        Objects.requireNonNull(toExclusive, "toExclusive must not be null");

        if (timeframe.isSourceTimeframe()) {
            throw new IllegalArgumentException(
                    "S1 cannot be used as an aggregation target"
            );
        }

        if (!fromInclusive.isBefore(toExclusive)) {
            throw new IllegalArgumentException(
                    "fromInclusive must be earlier than toExclusive"
            );
        }

        String bucketExpression = getBucketExpression(timeframe);

        String sql = """
                WITH aggregated AS (
                    SELECT
                        instrument_id,
                        price_type,

                        %s AS bucket_time,

                        MIN(candle_time) AS first_time,
                        MAX(candle_time) AS last_time,
                        MAX(high) AS high,
                        MIN(low) AS low,
                        SUM(volume) AS volume

                    FROM market_data

                    WHERE instrument_id = ?
                      AND timeframe = ?
                      AND price_type = ?
                      AND data_source = ?
                      AND candle_time >= ?
                      AND candle_time < ?

                    GROUP BY
                        instrument_id,
                        price_type,
                        bucket_time
                )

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

                SELECT
                    a.instrument_id,
                    ?,
                    a.bucket_time,
                    first_candle.open,
                    a.high,
                    a.low,
                    last_candle.close,
                    a.volume,
                    a.price_type,
                    ?

                FROM aggregated a

                JOIN market_data first_candle
                  ON first_candle.instrument_id = a.instrument_id
                 AND first_candle.timeframe = ?
                 AND first_candle.price_type = a.price_type
                 AND first_candle.data_source = ?
                 AND first_candle.candle_time = a.first_time

                JOIN market_data last_candle
                  ON last_candle.instrument_id = a.instrument_id
                 AND last_candle.timeframe = ?
                 AND last_candle.price_type = a.price_type
                 AND last_candle.data_source = ?
                 AND last_candle.candle_time = a.last_time

                ON CONFLICT (
                    instrument_id,
                    timeframe,
                    candle_time,
                    price_type,
                    data_source
                )
                DO NOTHING
                """.formatted(bucketExpression);

        int insertedCount = jdbcTemplate.update(
                sql,
                ps -> setParameters(
                        ps,
                        instrumentId,
                        timeframe,
                        priceType,
                        fromInclusive,
                        toExclusive
                )
        );

        return insertedCount;
    }

    private String getBucketExpression(Timeframe timeframe) {

        return switch (timeframe) {

            case M1, M5, M15, M30, H1, H4, D1 ->
                    """
                    TO_TIMESTAMP(
                        FLOOR(
                            EXTRACT(EPOCH FROM candle_time) / %d
                        ) * %d
                    )
                    """.formatted(
                            timeframe.getSeconds(),
                            timeframe.getSeconds()
                    );

            case W1 ->
                    """
                    (
                        DATE_TRUNC(
                            'week',
                            candle_time AT TIME ZONE 'UTC'
                        ) AT TIME ZONE 'UTC'
                    )
                    """;

            case MN1 ->
                    """
                    (
                        DATE_TRUNC(
                            'month',
                            candle_time AT TIME ZONE 'UTC'
                        ) AT TIME ZONE 'UTC'
                    )
                    """;

            case S1 -> throw new IllegalArgumentException(
                    "S1 cannot be used as an aggregation target"
            );
        };
    }

    private void setParameters(
            PreparedStatement ps,
            Long instrumentId,
            Timeframe timeframe,
            String priceType,
            Instant fromInclusive,
            Instant toExclusive
    ) throws SQLException {

        ps.setLong(1, instrumentId);
        ps.setString(2, SOURCE_TIMEFRAME);
        ps.setString(3, priceType);
        ps.setString(4, SOURCE_DATA);
        ps.setObject(5, fromInclusive.atOffset(ZoneOffset.UTC));
        ps.setObject(6, toExclusive.atOffset(ZoneOffset.UTC));

        ps.setString(7, timeframe.name());
        ps.setString(8, TARGET_DATA);

        ps.setString(9, SOURCE_TIMEFRAME);
        ps.setString(10, SOURCE_DATA);

        ps.setString(11, SOURCE_TIMEFRAME);
        ps.setString(12, SOURCE_DATA);
    }
}
