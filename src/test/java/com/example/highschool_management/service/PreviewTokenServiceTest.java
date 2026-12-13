package com.example.highschool_management.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PreviewTokenSignerTest {
    @Test
    void tokenBindsScopeAndSourceSnapshot() {
        PreviewTokenSigner tokens =
                new PreviewTokenSigner(JsonMapper.builder().build(), "test-signing-secret");
        Map<String, Object> source = Map.of("points", Map.of(3, 75));
        String token = tokens.tao(2, "YEAR", source);
        assertTrue(tokens.hopLe(token, 2, "YEAR", source));
        assertFalse(tokens.hopLe(token, 2, "HK1", source));
        assertFalse(tokens.hopLe(token, 2, "YEAR", Map.of("points", Map.of(3, 76))));
        assertFalse(tokens.hopLe(token + "x", 2, "YEAR", source));
    }
}
