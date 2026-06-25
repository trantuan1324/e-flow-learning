package com.rabbyte.e_flow_learning.shared.response;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiResponseTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void testSuccessResponseSerialization() throws Exception {
        LocalDateTime timestamp = LocalDateTime.of(2024, 1, 1, 0, 0, 0);
        ApiResponse<Map<String, String>> response = ApiResponse.<Map<String, String>>builder()
                .success(true)
                .message("OK")
                .data(Map.of("key", "value"))
                .timestamp(timestamp)
                .build();

        String json = objectMapper.writeValueAsString(response);

        // Verify key properties in json
        assertTrue(json.contains("\"success\":true"));
        assertTrue(json.contains("\"message\":\"OK\""));
        assertTrue(json.contains("\"data\":{\"key\":\"value\"}"));
        assertTrue(json.contains("\"timestamp\":\"2024-01-01T00:00:00\""));
    }

    @Test
    void testErrorResponseSerialization() throws Exception {
        LocalDateTime timestamp = LocalDateTime.of(2024, 1, 1, 0, 0, 0);
        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message("Error Occurred")
                .data(null)
                .timestamp(timestamp)
                .build();

        String json = objectMapper.writeValueAsString(response);

        // Verify key properties in json
        assertTrue(json.contains("\"success\":false"));
        assertTrue(json.contains("\"message\":\"Error Occurred\""));
        assertTrue(json.contains("\"data\":null"));
        assertTrue(json.contains("\"timestamp\":\"2024-01-01T00:00:00\""));
    }
}
