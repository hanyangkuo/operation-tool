package com.example.optools.exec;

import com.example.optools.config.TargetRegistry;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;

@Component
class JdbcTargetSessionFactory implements TargetSessionFactory {

    private final TargetRegistry targetRegistry;

    JdbcTargetSessionFactory(TargetRegistry targetRegistry) {
        this.targetRegistry = targetRegistry;
    }

    @Override
    public TargetSession open(String targetId, Duration statementTimeout) {
        DataSource dataSource = targetRegistry.dataSource(targetId);
        try {
            Connection connection = dataSource.getConnection();
            connection.setAutoCommit(false);
            return new JdbcTargetSession(connection, statementTimeout);
        } catch (SQLException e) {
            throw new TargetExecutionException(e.getMessage(), e);
        }
    }
}
