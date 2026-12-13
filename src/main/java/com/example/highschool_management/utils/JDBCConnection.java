package com.example.highschool_management.utils;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.stereotype.Component;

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
