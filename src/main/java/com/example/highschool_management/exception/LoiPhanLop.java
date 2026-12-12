package com.example.highschool_management.exception;

import java.util.List;

public class LoiPhanLop extends RuntimeException {
    public record DongLoi(String field, long id, String message) {}
    private final List<DongLoi> issues;

    public LoiPhanLop(List<DongLoi> issues) {
        super("Có dữ liệu chưa hợp lệ. Vui lòng kiểm tra các dòng được báo lỗi.");
        this.issues = List.copyOf(issues);
    }

    public List<DongLoi> getIssues() {
        return issues;
    }
}
