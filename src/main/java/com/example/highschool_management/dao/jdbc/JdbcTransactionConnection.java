package com.example.highschool_management.dao.jdbc;

import java.sql.Connection;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DataSourceUtils;

final class JdbcTransactionConnection implements AutoCloseable {
    private final DataSource dataSource;
    private final Connection connection;

    JdbcTransactionConnection(DataSource dataSource) {
        this.dataSource = dataSource;
        this.connection = DataSourceUtils.getConnection(dataSource);
    }

    Connection get() {
        return connection;
    }

    @Override
    public void close() {
        DataSourceUtils.releaseConnection(connection, dataSource);
    }
}
