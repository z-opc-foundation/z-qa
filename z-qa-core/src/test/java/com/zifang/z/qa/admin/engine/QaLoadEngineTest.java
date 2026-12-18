package com.zifang.z.qa.admin.engine;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QaLoadEngineTest {

    private static HttpServer server;
    private static String baseUrl;

    @BeforeAll
    static void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/ok", ex -> respond(ex, 200, "{\"code\":200}"));
        server.createContext("/fail", ex -> respond(ex, 500, "{\"code\":500}"));
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(16));
        server.start();
    }

    @AfterAll
    static void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private static void respond(HttpExchange ex, int status, String body) throws java.io.IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json;charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private QaLoadEngine.LoadSpec spec(String path) {
        QaLoadEngine.LoadSpec s = new QaLoadEngine.LoadSpec();
        s.url = baseUrl + path;
        s.method = "GET";
        s.concurrency = 4;
        s.durationSec = 1;
        s.rampSec = 0;
        s.timeoutMs = 2000;
        return s;
    }

    @Test
    void collects_requests_latency_and_success_for_2xx() {
        QaLoadEngine.LoadStats stats = QaLoadEngine.run(spec("/ok"), () -> false);

        assertTrue(stats.totalRequests > 0, "should send requests");
        assertEquals(stats.totalRequests, stats.successRequests);
        assertEquals(0, stats.failedRequests);
        assertEquals(0.0, stats.errorRate, 0.001);
        assertTrue(stats.qps > 0);
        assertTrue(stats.avgMs >= 0);
        assertTrue(stats.p50Ms >= stats.minMs);
        assertTrue(stats.p95Ms >= stats.p50Ms);
        assertTrue(stats.p99Ms >= stats.p95Ms);
        assertTrue(stats.maxMs >= stats.p99Ms);
        assertEquals(Long.valueOf(stats.totalRequests), stats.statusCounts.get(200));
        assertTrue(stats.errorSamples.isEmpty());
    }

    @Test
    void counts_5xx_as_failed_and_records_samples() {
        QaLoadEngine.LoadStats stats = QaLoadEngine.run(spec("/fail"), () -> false);

        assertTrue(stats.totalRequests > 0);
        assertEquals(0, stats.successRequests);
        assertEquals(stats.totalRequests, stats.failedRequests);
        assertEquals(100.0, stats.errorRate, 0.001);
        assertEquals(Long.valueOf(stats.totalRequests), stats.statusCounts.get(500));
        assertFalse(stats.errorSamples.isEmpty());
        assertTrue(stats.errorSamples.get(0).contains("HTTP 500"));
    }

    @Test
    void expected_status_overrides_default_2xx() {
        QaLoadEngine.LoadSpec s = spec("/fail");
        s.expectedStatus = 500;
        QaLoadEngine.LoadStats stats = QaLoadEngine.run(s, () -> false);

        assertTrue(stats.totalRequests > 0);
        assertEquals(stats.totalRequests, stats.successRequests);
        assertEquals(0, stats.failedRequests);
    }

    @Test
    void aborted_before_start_sends_no_requests() {
        QaLoadEngine.LoadStats stats = QaLoadEngine.run(spec("/ok"), () -> true);

        assertEquals(0, stats.totalRequests);
        assertEquals(0, stats.p95Ms);
        assertEquals(0.0, stats.qps, 0.001);
    }
}
