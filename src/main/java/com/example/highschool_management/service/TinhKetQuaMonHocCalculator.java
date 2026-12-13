package com.example.highschool_management.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TinhKetQuaMonHocCalculator {
    public BigDecimal tinhDiemHocKy(List<Integer> diemNhan10, int soDiemTx) {
        if (diemNhan10 == null || diemNhan10.size() != soDiemTx + 2 || soDiemTx < 0) return null;
        BigDecimal tx =
                diemNhan10.subList(0, soDiemTx).stream()
                        .map(v -> BigDecimal.valueOf(v, 1))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal gk = BigDecimal.valueOf(diemNhan10.get(soDiemTx), 1);
        BigDecimal ck = BigDecimal.valueOf(diemNhan10.get(soDiemTx + 1), 1);
        return tx.add(gk.multiply(BigDecimal.valueOf(2)))
                .add(ck.multiply(BigDecimal.valueOf(3)))
                .divide(BigDecimal.valueOf(soDiemTx + 5L), 1, RoundingMode.HALF_UP);
    }

    public BigDecimal tinhDiemCaNam(BigDecimal hk1, BigDecimal hk2) {
        if (hk1 == null || hk2 == null) return null;
        return hk1.add(hk2.multiply(BigDecimal.valueOf(2)))
                .divide(BigDecimal.valueOf(3), 1, RoundingMode.HALF_UP);
    }

    public String tinhMonMuc(List<String> ketQuaCacLan) {
        if (ketQuaCacLan == null
                || ketQuaCacLan.isEmpty()
                || ketQuaCacLan.stream().anyMatch(v -> v == null || v.isBlank())) return null;
        return ketQuaCacLan.contains("CD")
                ? "CD"
                : ketQuaCacLan.stream().allMatch("D"::equals) ? "D" : null;
    }
}
