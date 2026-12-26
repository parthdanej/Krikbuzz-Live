package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.HealthResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;

@Service
public class HealthService {

    private static final Logger LOGGER = LoggerFactory.getLogger(HealthService.class);

    private final DataSource dataSource;

    public HealthService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public HealthResponse getHealth() {
        String databaseStatus = getDatabaseStatus();
        String serviceStatus = "UP".equals(databaseStatus) ? "UP" : "DOWN";
        String contractStatus = "UP".equals(serviceStatus) ? "ok" : "error";
        return new HealthResponse(contractStatus, serviceStatus, databaseStatus, "krikbuzz-live-api", Instant.now());
    }

    private String getDatabaseStatus() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2) ? "UP" : "DOWN";
        } catch (SQLException exception) {
            LOGGER.warn("PostgreSQL health check failed", exception);
            return "DOWN";
        }
    }
}