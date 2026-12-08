package com.example.highschool_management.utils;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@Component
public class JDBCConnection {

    private static DataSource dataSource = null;

    public JDBCConnection(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}
