package com.example.highschool_management.dao.jdbc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.time.LocalDateTime;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NhatKyThayDoiDaoTest {
    private static final Instant THOI_DIEM = Instant.parse("2026-12-11T19:36:28.895117500Z");
    private static final LocalDateTime THOI_DIEM_UTC =
            LocalDateTime.parse("2026-12-11T19:36:28.895117");

    private final DataSource dataSource = mock(DataSource.class);
    private final Connection connection = mock(Connection.class);
    private final PreparedStatement statement = mock(PreparedStatement.class);
    private final NhatKyThayDoiDaoImpl dao = new NhatKyThayDoiDaoImpl(dataSource);

    @BeforeEach
    void chuanBiKetNoi() throws Exception {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeUpdate()).thenReturn(1);
    }

    @Test
    void ghiTheoMaTaiKhoanBangNgayGioUtc() throws Exception {
        dao.ghi(1, THOI_DIEM, "DOT_NHAP_DIEM", "2", "TAO", "{}");

        verify(statement).setObject(2, THOI_DIEM_UTC);
        verify(statement).executeUpdate();
    }

    @Test
    void ghiTheoTenDangNhapBangNgayGioUtc() throws Exception {
        dao.ghiTaiKhoanTheoTenDangNhap("admin", THOI_DIEM, "DOT_NHAP_DIEM", "2", "TAO", "{}");

        verify(statement).setObject(1, THOI_DIEM_UTC);
        verify(statement).executeUpdate();
    }
}
