package com.example.highschool_management.dto.response;

import java.time.Instant;
import java.util.List;

public record NhatKyResponse(List<Dong> items, long total, int page, int size,
                             List<String> entities, List<String> actions) {
    public record Dong(long id, Instant time, String login, String name,
                       String entity, String objectKey, String action) {}
    public record ChiTiet(Dong entry, Object changes) {}
}
