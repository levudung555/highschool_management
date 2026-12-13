package com.example.highschool_management.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.example.highschool_management.dao.DotNhapDiemDao;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.validator.DotNhapDiemValidator;
import java.util.List;
import org.junit.jupiter.api.Test;

class DotNhapDiemValidatorTest {
    private final DotNhapDiemDao dao = mock(DotNhapDiemDao.class);
    private final DotNhapDiemValidator validator = new DotNhapDiemValidator(dao);

    @Test
    void duplicateColumnIdsRejected() {
        AppException ex =
                assertThrows(
                        AppException.class, () -> validator.danhSachCotDiem(List.of(1L, 1L), 4));
        assertEquals(ErrorCode.COT_DIEM_TRUNG_LAP, ex.getErrorCode());
        verifyNoInteractions(dao);
    }

    @Test
    void blankNameIsRejectedAndValidNameTrimmed() {
        AppException ex = assertThrows(AppException.class, () -> validator.ten("  "));
        assertEquals(ErrorCode.INVALID_KEY, ex.getErrorCode());
        assertEquals("Đợt TX", validator.ten("  Đợt TX  "));
    }
}
