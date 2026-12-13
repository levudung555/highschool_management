package com.example.highschool_management.exception;

import com.example.highschool_management.dto.response.KetChuyenResponse.Loi;
import java.util.List;

public class LoiKetChuyen extends RuntimeException {
    private final List<Loi> issues;

    public LoiKetChuyen(List<Loi> issues) {
        super("Có hồ sơ chưa đủ điều kiện. Chưa kết chuyển học sinh nào.");
        this.issues = List.copyOf(issues);
    }

    public List<Loi> getIssues() {
        return issues;
    }
}
