package com.example.optools.exec;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterUtils;
import org.springframework.jdbc.core.namedparam.ParsedSql;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Duration;

/** 真正碰 JDBC 的地方。命名參數解析借用 Spring JDBC 的 NamedParameterUtils，不自己刻。 */
class JdbcTargetSession implements TargetSession {

    private final Connection connection;
    private final Duration statementTimeout;

    JdbcTargetSession(Connection connection, Duration statementTimeout) {
        this.connection = connection;
        this.statementTimeout = statementTimeout;
    }

    @Override
    public int execute(BoundStatement statement) {
        ParsedSql parsedSql = NamedParameterUtils.parseSqlStatement(statement.sql());
        SqlParameterSource paramSource = new MapSqlParameterSource(statement.parameters());
        String jdbcSql = NamedParameterUtils.substituteNamedParameters(parsedSql, paramSource);
        Object[] values = NamedParameterUtils.buildValueArray(parsedSql, paramSource, null);

        try (PreparedStatement ps = connection.prepareStatement(jdbcSql)) {
            ps.setQueryTimeout((int) statementTimeout.toSeconds());
            for (int i = 0; i < values.length; i++) {
                ps.setObject(i + 1, values[i]);
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new TargetExecutionException(e.getMessage(), e);
        }
    }

    @Override
    public void commit() {
        try {
            connection.commit();
        } catch (SQLException e) {
            throw new TargetExecutionException(e.getMessage(), e);
        }
    }

    @Override
    public void rollback() {
        try {
            connection.rollback();
        } catch (SQLException e) {
            throw new TargetExecutionException(e.getMessage(), e);
        }
    }

    @Override
    public void close() throws Exception {
        connection.close();
    }
}
