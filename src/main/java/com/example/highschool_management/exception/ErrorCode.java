package com.example.highschool_management.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized Exception", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHENTICATION_FAILED(1001, "Authentication failed", HttpStatus.UNAUTHORIZED),
    USER_NOT_EXISTED(1002, "User not existed", HttpStatus.NOT_FOUND),
    INVALID_KEY(1003, "Invalid input", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(1004, "You do not have permission", HttpStatus.FORBIDDEN),
    DOT_NHAP_DIEM_NOT_FOUND(1101, "Không tìm thấy đợt nhập điểm", HttpStatus.NOT_FOUND),
    HOC_KY_NOT_FOUND(1102, "Không tìm thấy học kỳ", HttpStatus.NOT_FOUND),
    COT_DIEM_NOT_FOUND(
            1103, "Một hoặc nhiều cột điểm không tồn tại", HttpStatus.UNPROCESSABLE_ENTITY),
    COT_DIEM_KHAC_HOC_KY(
            1104, "Cột điểm không thuộc học kỳ đã chọn", HttpStatus.UNPROCESSABLE_ENTITY),
    COT_DIEM_TRUNG_LAP(1105, "Danh sách cột điểm chứa ID trùng", HttpStatus.UNPROCESSABLE_ENTITY),
    DOT_NHAP_DIEM_TRUNG_TEN(1106, "Tên đợt đã tồn tại trong học kỳ", HttpStatus.CONFLICT),
    KHOANG_THOI_GIAN_KHONG_HOP_LE(
            1107, "Ngày kết thúc phải bằng hoặc sau ngày bắt đầu", HttpStatus.UNPROCESSABLE_ENTITY),
    DANH_SACH_COT_DIEM_RONG(
            1108, "Danh sách cột điểm không được để trống", HttpStatus.UNPROCESSABLE_ENTITY),
    PHIEN_BAN_XUNG_DOT(1109, "Dữ liệu đã được thay đổi bởi yêu cầu khác", HttpStatus.CONFLICT),
    LY_DO_KHONG_HOP_LE(1110, "Lý do không được để trống", HttpStatus.BAD_REQUEST),
    THAM_SO_PHAN_TRANG_KHONG_HOP_LE(
            1111, "Tham số phân trang không hợp lệ", HttpStatus.BAD_REQUEST),
    NHAP_DIEM_DOT_DANG_KHOA(1112, "Đợt nhập điểm đang bị khóa", HttpStatus.CONFLICT),
    NHAP_DIEM_CHUA_BAT_DAU(1113, "Đợt nhập điểm chưa bắt đầu", HttpStatus.CONFLICT),
    NHAP_DIEM_DA_HET_HAN(1114, "Đợt nhập điểm đã hết hạn", HttpStatus.CONFLICT),
    COT_DIEM_KHONG_THUOC_DOT(
            1115, "Cột điểm không nằm trong đợt nhập điểm", HttpStatus.UNPROCESSABLE_ENTITY),
    KHONG_TIM_THAY_LOP(1201, "Không tìm thấy lớp học", HttpStatus.NOT_FOUND),
    HOC_KY_KHONG_TIM_THAY(1202, "Không tìm thấy học kỳ", HttpStatus.NOT_FOUND),
    LOP_HOC_KY_KHONG_HOP_LE(
            1203, "Lớp học và học kỳ không thuộc cùng năm học", HttpStatus.UNPROCESSABLE_ENTITY),
    COT_DIEM_SAI_PHAM_VI(
            1204, "Cột điểm không thuộc lớp và học kỳ đã chọn", HttpStatus.UNPROCESSABLE_ENTITY),
    COT_DIEM_TRUNG_TRONG_YEU_CAU(
            1205, "Danh sách chứa cột điểm bị lặp", HttpStatus.UNPROCESSABLE_ENTITY),
    COT_DIEM_DA_KHOA(1206, "Cột điểm đang bị khóa", HttpStatus.CONFLICT),
    NHAN_XET_DA_KHOA(1207, "Nhận xét rèn luyện đang bị khóa", HttpStatus.CONFLICT),
    MUC_REN_LUYEN_DA_KHOA(1208, "Mức rèn luyện đang bị khóa", HttpStatus.CONFLICT),
    TRANG_THAI_KHOA_KHONG_DUOC_TRUYEN(
            1209,
            "Cần truyền ít nhất một trạng thái khóa rèn luyện",
            HttpStatus.UNPROCESSABLE_ENTITY),
    PHIEN_BAN_KHOA_XUNG_DOT(
            1210, "Cấu hình khóa đã được thay đổi bởi yêu cầu khác", HttpStatus.CONFLICT),
    DANH_SACH_COT_DIEM_KHOA_RONG(
            1211, "Danh sách cột điểm không được để trống", HttpStatus.UNPROCESSABLE_ENTITY),
    COT_DIEM_KHONG_HOP_LE(
            1212, "Cột điểm áp dụng cho lớp không tồn tại", HttpStatus.UNPROCESSABLE_ENTITY),
    KHONG_CO_QUYEN_NHAP_DIEM(1301, "Không có quyền nhập loại điểm này", HttpStatus.FORBIDDEN),
    KHONG_CO_QUYEN_XEM_SO_DIEM(1302, "Không có quyền xem sổ điểm này", HttpStatus.FORBIDDEN),
    KHONG_CO_PHAN_CONG_GIANG_DAY(
            1303, "Không có phân công giảng dạy phù hợp", HttpStatus.FORBIDDEN),
    MON_LOP_HOC_KY_KHONG_TIM_THAY(
            1304, "Không tìm thấy môn học trong lớp và học kỳ", HttpStatus.NOT_FOUND),
    DOT_NHAP_DIEM_KHONG_TIM_THAY(
            1305, "Không tìm thấy đợt nhập điểm phù hợp", HttpStatus.NOT_FOUND),
    HOC_SINH_KHONG_THUOC_LOP(
            1306, "Học sinh không thuộc lớp tại ngày chốt", HttpStatus.UNPROCESSABLE_ENTITY),
    HOC_SINH_KHONG_DUOC_NHAP_DIEM(
            1307, "Học sinh không được nhập điểm thông thường", HttpStatus.UNPROCESSABLE_ENTITY),
    CHUA_DANG_KY_HOC_MON(1308, "Học sinh chưa đăng ký học môn", HttpStatus.UNPROCESSABLE_ENTITY),
    SAI_HINH_THUC_DANH_GIA(
            1310,
            "Giá trị không phù hợp hình thức đánh giá môn học",
            HttpStatus.UNPROCESSABLE_ENTITY),
    DIEM_SO_KHONG_HOP_LE(
            1311,
            "Điểm phải từ 0 đến 10 và tối đa một chữ số thập phân",
            HttpStatus.UNPROCESSABLE_ENTITY),
    TRUNG_O_DIEM(1312, "Yêu cầu chứa ô điểm bị lặp", HttpStatus.UNPROCESSABLE_ENTITY),
    DANH_SACH_DIEM_RONG(
            1313, "Danh sách điểm không được để trống", HttpStatus.UNPROCESSABLE_ENTITY),
    DIEM_THUOC_LOP_CU(1314, "Không thể sửa điểm đã ghi nhận ở lớp cũ", HttpStatus.CONFLICT),
    NAM_HOC_DA_KET_CHUYEN(
            1315, "Không thể sửa điểm đã được dùng cho kết chuyển năm học", HttpStatus.CONFLICT),
    XUNG_DOT_PHIEN_BAN_DIEM(1316, "Điểm đã được cập nhật bởi yêu cầu khác", HttpStatus.CONFLICT),
    DOT_NHAP_DIEM_SAI_HOC_KY(
            1317, "Đợt nhập điểm không thuộc học kỳ của môn lớp", HttpStatus.UNPROCESSABLE_ENTITY),
    XUNG_DOT_GHI_DU_LIEU(
            1318,
            "Dữ liệu đang được cập nhật bởi thao tác khác. Hãy tải lại và thử lại.",
            HttpStatus.CONFLICT),
    DU_LIEU_NGUON_DA_THAY_DOI(
            1401, "Dữ liệu nguồn đã thay đổi, vui lòng xem trước lại", HttpStatus.CONFLICT),
    PREVIEW_TOKEN_KHONG_HOP_LE(
            1402, "Preview token không hợp lệ hoặc đã hết hiệu lực", HttpStatus.CONFLICT),
    XUNG_DOT_YEU_CAU(1403, "Idempotency-Key đã được dùng với nội dung khác", HttpStatus.CONFLICT),
    THIEU_DU_LIEU_TONG_HOP(
            1404, "Dữ liệu chưa đủ điều kiện tổng hợp hoặc chốt", HttpStatus.UNPROCESSABLE_ENTITY),
    DANH_GIA_LAI_KHONG_HOP_LE(
            1405,
            "Thông tin đánh giá lại không hợp lệ hoặc không đủ căn cứ",
            HttpStatus.UNPROCESSABLE_ENTITY),
    KHONG_TIM_THAY_HOC_SINH(1406, "Không tìm thấy hồ sơ học sinh theo năm", HttpStatus.NOT_FOUND);

    ErrorCode(int code, String message, HttpStatus statusCode) {
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }

    private final int code;
    private final String message;
    private final HttpStatus statusCode;
}
