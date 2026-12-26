package com.krikbuzz.live.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.SQLException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PredictionSchemaMigration implements ApplicationRunner {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public PredictionSchemaMigration(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws SQLException {
        try (var connection = dataSource.getConnection()) {
            if (!"PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())) {
                return;
            }
        }

        jdbcTemplate.execute("ALTER TABLE predictions ADD COLUMN IF NOT EXISTS innings_number INTEGER");
        jdbcTemplate.execute("ALTER TABLE predictions ADD COLUMN IF NOT EXISTS runs_bucket VARCHAR(16)");
        jdbcTemplate.execute("ALTER TABLE predictions ADD COLUMN IF NOT EXISTS settled BOOLEAN");
        boolean hasLegacyRuns = columnExists("predicted_runs");
        String oldRunsColumn = hasLegacyRuns
                ? "CASE WHEN predicted_runs <= 5 THEN 'ZERO_TO_FIVE' "
                        + "WHEN predicted_runs <= 10 THEN 'SIX_TO_TEN' ELSE 'ELEVEN_PLUS' END"
                : "'ZERO_TO_FIVE'";
        jdbcTemplate.execute("UPDATE predictions SET "
                + "innings_number = COALESCE(innings_number, 1), "
                + "runs_bucket = " + (hasLegacyRuns ? oldRunsColumn : "COALESCE(runs_bucket, " + oldRunsColumn + ")")
                + ", "
                + "settled = COALESCE(settled, FALSE)");
        jdbcTemplate.execute("ALTER TABLE predictions ALTER COLUMN innings_number SET DEFAULT 1");
        jdbcTemplate.execute("ALTER TABLE predictions ALTER COLUMN innings_number SET NOT NULL");
        jdbcTemplate.execute("ALTER TABLE predictions ALTER COLUMN runs_bucket SET DEFAULT 'ZERO_TO_FIVE'");
        jdbcTemplate.execute("ALTER TABLE predictions ALTER COLUMN runs_bucket SET NOT NULL");
        jdbcTemplate.execute("ALTER TABLE predictions ALTER COLUMN settled SET DEFAULT FALSE");
        jdbcTemplate.execute("ALTER TABLE predictions ALTER COLUMN settled SET NOT NULL");
        jdbcTemplate.execute("ALTER TABLE predictions DROP CONSTRAINT IF EXISTS uk_predictions_user_match_over");

        if (columnExists("predicted_runs")) {
            jdbcTemplate.execute("ALTER TABLE predictions DROP COLUMN predicted_runs");
        }
        if (columnExists("predicted_wickets")) {
            jdbcTemplate.execute("ALTER TABLE predictions DROP COLUMN predicted_wickets");
        }
        Boolean constraintExists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM pg_constraint "
                        + "WHERE conname = 'uk_predictions_user_match_innings_over' "
                        + "AND conrelid = 'predictions'::regclass)",
                Boolean.class);
        if (!Boolean.TRUE.equals(constraintExists)) {
            jdbcTemplate.execute("ALTER TABLE predictions ADD CONSTRAINT "
                    + "uk_predictions_user_match_innings_over "
                    + "UNIQUE (user_id, match_id, innings_number, over_number)");
        }
    }

    private boolean columnExists(String columnName) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM information_schema.columns "
                        + "WHERE table_schema = current_schema() AND table_name = 'predictions' "
                        + "AND column_name = ?)",
                Boolean.class,
                columnName);
        return Boolean.TRUE.equals(exists);
    }
}
