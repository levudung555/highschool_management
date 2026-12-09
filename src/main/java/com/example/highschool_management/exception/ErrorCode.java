package com.example.highschool_management.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized Exception", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHENTICATION_FAILED(1001,"Authentication failed", HttpStatus.UNAUTHORIZED),
    USER_NOT_EXISTED(1002, "User not existed", HttpStatus.NOT_FOUND),
    INVALID_KEY(1003,"Invalid input",HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(1004,"You do not have permission",HttpStatus.FORBIDDEN),
    DOT_NHAP_DIEM_NOT_FOUND(1101, "Không tìm thấy đợt nhập điểm", HttpStatus.NOT_FOUND),
    HOC_KY_NOT_FOUND(1102, "Không tìm thấy học kỳ", HttpStatus.NOT_FOUND),
    COT_DIEM_NOT_FOUND(1103, "Một hoặc nhiều cột điểm không tồn tại", HttpStatus.UNPROCESSABLE_ENTITY),
    COT_DIEM_KHAC_HOC_KY(1104, "Cột điểm không thuộc học kỳ đã chọn", HttpStatus.UNPROCESSABLE_ENTITY),
    COT_DIEM_TRUNG_LAP(1105, "Danh sách cột điểm chứa ID trùng", HttpStatus.UNPROCESSABLE_ENTITY),
    DOT_NHAP_DIEM_TRUNG_TEN(1106, "Tên đợt đã tồn tại trong học kỳ", HttpStatus.CONFLICT),
    KHOANG_THOI_GIAN_KHONG_HOP_LE(1107, "Ngày kết thúc phải bằng hoặc sau ngày bắt đầu", HttpStatus.UNPROCESSABLE_ENTITY),
    DANH_SACH_COT_DIEM_RONG(1108, "Danh sách cột điểm không được để trống", HttpStatus.UNPROCESSABLE_ENTITY),
    PHIEN_BAN_XUNG_DOT(1109, "Dữ liệu đã được thay đổi bởi yêu cầu khác", HttpStatus.CONFLICT),
    LY_DO_KHONG_HOP_LE(1110, "Lý do không được để trống", HttpStatus.BAD_REQUEST),
    THAM_SO_PHAN_TRANG_KHONG_HOP_LE(1111, "Tham số phân trang không hợp lệ", HttpStatus.BAD_REQUEST),
    NHAP_DIEM_DOT_DANG_KHOA(1112, "Đợt nhập điểm đang bị khóa", HttpStatus.CONFLICT),
    NHAP_DIEM_CHUA_BAT_DAU(1113, "Đợt nhập điểm chưa bắt đầu", HttpStatus.CONFLICT),
    NHAP_DIEM_DA_HET_HAN(1114, "Đợt nhập điểm đã hết hạn", HttpStatus.CONFLICT),
    COT_DIEM_KHONG_THUOC_DOT(1115, "Cột điểm không nằm trong đợt nhập điểm", HttpStatus.UNPROCESSABLE_ENTITY);

    ErrorCode(int code, String message, HttpStatus statusCode){
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }

    private final int code;
    private final String message;
    private final HttpStatus statusCode;
}
