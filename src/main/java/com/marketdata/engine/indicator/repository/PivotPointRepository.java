
package com.marketdata.engine.indicator.repository;

import com.marketdata.engine.indicator.calculation.PivotPointCalculator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;

@Repository
public class PivotPointRepository {

    private final JdbcTemplate jdbcTemplate;

    public PivotPointRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void savePivotPoints(
            long instrumentId,
            String priceType,
            String dataSource,
            String pivotPeriod,
            Instant effectivePeriodStart,
            Instant sourcePeriodStart,
            Instant sourcePeriodEnd,
            PivotPointCalculator.PivotPoints points
    ) {

        String sql = """
                INSERT INTO market_pivot_points (
                    instrument_id,
                    price_type,
                    data_source,
                    pivot_period,
                    effective_period_start,
                    source_period_start,
                    source_period_end,
                    pivot,
                    resistance_1,
                    resistance_2,
                    resistance_3,
                    support_1,
                    support_2,
                    support_3
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (
                    instrument_id,
                    price_type,
                    data_source,
                    pivot_period,
                    effective_period_start
                )
                DO UPDATE SET
                    source_period_start = EXCLUDED.source_period_start,
                    source_period_end = EXCLUDED.source_period_end,
                    pivot = EXCLUDED.pivot,
                    resistance_1 = EXCLUDED.resistance_1,
                    resistance_2 = EXCLUDED.resistance_2,
                    resistance_3 = EXCLUDED.resistance_3,
                    support_1 = EXCLUDED.support_1,
                    support_2 = EXCLUDED.support_2,
                    support_3 = EXCLUDED.support_3,
                    calculated_at = CURRENT_TIMESTAMP
                """;

        jdbcTemplate.update(
                sql,
                instrumentId,
                priceType,
                dataSource,
                pivotPeriod,
                Timestamp.from(effectivePeriodStart),
                Timestamp.from(sourcePeriodStart),
                Timestamp.from(sourcePeriodEnd),
                points.pivot(),
                points.resistance1(),
                points.resistance2(),
                points.resistance3(),
                points.support1(),
                points.support2(),
                points.support3()
        );
    }
}
