package com.zifang.z.qa.admin.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QaChaosSupportTest {

    @Test
    void normalizes_fault_type_and_params() {
        assertEquals("HTTP_ERROR", QaChaosSupport.normalizeFaultType("http_error"));
        String defaultParams = QaChaosSupport.normalizeFaultParams("HTTP_ERROR", null);
        assertTrue(defaultParams.contains("\"status\":503"));
        assertTrue(defaultParams.contains("chaos injected"));
        String latency = QaChaosSupport.normalizeFaultParams("LATENCY", "{\"delayMs\":200}");
        assertTrue(latency.contains("\"delayMs\":200"));
        String error = QaChaosSupport.normalizeFaultParams("HTTP_ERROR", "{\"status\":502,\"body\":\"bad\"}");
        assertTrue(error.contains("\"status\":502"));
        assertTrue(error.contains("\"body\":\"bad\""));
    }

    @Test
    void rejects_invalid_fault_params() {
        assertThrows(IllegalArgumentException.class, () -> QaChaosSupport.normalizeFaultType("DROP_DB"));
        assertThrows(IllegalArgumentException.class, () -> QaChaosSupport.normalizeFaultParams("LATENCY", "{\"delayMs\":-1}"));
        assertThrows(IllegalArgumentException.class, () -> QaChaosSupport.normalizeFaultParams("HTTP_ERROR", "{\"status\":999}"));
        assertThrows(IllegalArgumentException.class, () -> QaChaosSupport.normalizeFaultParams("LATENCY", "not-json"));
        assertThrows(IllegalArgumentException.class, () -> QaChaosSupport.normalizeRate(101));
    }

    @Test
    void parses_fault_defaults() {
        QaChaosSupport.Fault latency = QaChaosSupport.parseFault("LATENCY", null);
        assertEquals(500, latency.delayMs);
        QaChaosSupport.Fault err = QaChaosSupport.parseFault("HTTP_ERROR", "{}");
        assertEquals(503, err.status);
        assertEquals(QaChaosSupport.DEFAULT_ERROR_BODY, err.body);
        QaChaosSupport.Fault timeout = QaChaosSupport.parseFault("TIMEOUT", null);
        assertEquals(0, timeout.delayMs);
    }

    @Test
    void matches_method_and_url_glob_or_substring() {
        assertTrue(QaChaosSupport.matches("*", "/api/orders/*", "GET", "http://x/api/orders/123"));
        assertFalse(QaChaosSupport.matches("POST", "/api/orders/*", "GET", "http://x/api/orders/123"));
        assertTrue(QaChaosSupport.matches("get", "/orders", "GET", "http://x/api/orders/123"));
        assertFalse(QaChaosSupport.matches("*", "/payments/*", "GET", "http://x/api/orders/123"));
        assertTrue(QaChaosSupport.matches("*", "/payments/*,/orders/*", "GET", "http://x/api/orders/123"));
    }

    @Test
    void normalizes_method_and_pattern() {
        assertEquals("*", QaChaosSupport.normalizeTargetMethod(null));
        assertEquals("*", QaChaosSupport.normalizeTargetMethod("ANY"));
        assertEquals("POST", QaChaosSupport.normalizeTargetMethod("post"));
        assertThrows(IllegalArgumentException.class, () -> QaChaosSupport.normalizeTargetMethod("BREW"));
        assertThrows(IllegalArgumentException.class, () -> QaChaosSupport.normalizeTargetPattern("  "));
    }
}
