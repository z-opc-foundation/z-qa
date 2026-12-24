package com.zifang.z.qa.admin.engine;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QaEvalEngineTest {

    private static HttpServer server;
    private static String baseUrl;
    private static final AtomicReference<String> lastRequest = new AtomicReference<>();

    @BeforeAll
    static void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/v1/chat/completions", ex -> {
            lastRequest.set(new String(readAll(ex), StandardCharsets.UTF_8));
            respond(ex, 200, "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"你好，世界\"}}],\"usage\":{\"total_tokens\":42}}");
        });
        server.createContext("/no-choices", ex -> respond(ex, 200, "{\"usage\":{\"total_tokens\":1}}"));
        server.createContext("/error", ex -> respond(ex, 502, "{\"error\":\"bad gateway\"}"));
        server.start();
    }

    @AfterAll
    static void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private static byte[] readAll(HttpExchange ex) throws IOException {
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[2048];
        int n;
        while ((n = ex.getRequestBody().read(buf)) > 0) {
            baos.write(buf, 0, n);
        }
        return baos.toByteArray();
    }

    private static void respond(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json;charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private QaEvalEngine.ChatSpec spec(String path, String template) {
        QaEvalEngine.ChatSpec s = new QaEvalEngine.ChatSpec();
        s.targetUrl = baseUrl + path;
        s.model = "test-model";
        s.promptTemplate = template;
        s.timeoutMs = 3000;
        return s;
    }

    @Test
    void renders_prompt_with_placeholder_or_passthrough() {
        assertEquals("Q: 你好", QaEvalEngine.renderPrompt("Q: {{input}}", "你好"));
        assertEquals("Q: 你好", QaEvalEngine.renderPrompt("Q: ${input}", "你好"));
        assertEquals("你好", QaEvalEngine.renderPrompt("", "你好"));
        assertEquals("fixed prompt", QaEvalEngine.renderPrompt("fixed prompt", "你好"));
    }

    @Test
    void chat_returns_content_and_tokens_from_openai_shape() {
        lastRequest.set(null);
        QaEvalEngine.ChatResponse resp = QaEvalEngine.chat(spec("/v1/chat/completions", "Q: {{input}}"), "ping");

        assertTrue(resp.ok, String.valueOf(resp.error));
        assertEquals(200, resp.httpStatus);
        assertEquals("你好，世界", resp.content);
        assertEquals(42L, resp.tokens);
        assertTrue(resp.latencyMs >= 0);
        String req = lastRequest.get();
        assertNotNull(req);
        assertTrue(req.contains("test-model"));
        assertTrue(req.contains("Q: ping"));
    }

    @Test
    void chat_reports_error_on_non_2xx() {
        QaEvalEngine.ChatResponse resp = QaEvalEngine.chat(spec("/error", "{{input}}"), "x");

        assertFalse(resp.ok);
        assertEquals(502, resp.httpStatus);
        assertNotNull(resp.error);
        assertTrue(resp.error.contains("HTTP 502"));
    }

    @Test
    void chat_reports_error_when_choices_missing() {
        QaEvalEngine.ChatResponse resp = QaEvalEngine.chat(spec("/no-choices", "{{input}}"), "x");

        assertFalse(resp.ok);
        assertNotNull(resp.error);
        assertTrue(resp.error.contains("choices"));
    }

    @Test
    void chat_reports_error_on_empty_target_url() {
        QaEvalEngine.ChatSpec s = new QaEvalEngine.ChatSpec();
        s.targetUrl = " ";
        QaEvalEngine.ChatResponse resp = QaEvalEngine.chat(s, "x");

        assertFalse(resp.ok);
        assertNotNull(resp.error);
    }

    @Test
    void judge_exact_trims_and_compares() {
        assertTrue(QaEvalEngine.judge("EXACT", null, " 42 ", "42").passed);
        assertFalse(QaEvalEngine.judge("EXACT", null, "42", "43").passed);
    }

    @Test
    void judge_contains_requires_all_keywords() {
        assertTrue(QaEvalEngine.judge("CONTAINS", null, "北京|上海", "北京和上海的天气都不错").passed);
        QaEvalEngine.JudgeResult fail = QaEvalEngine.judge("CONTAINS", null, "北京|上海", "只有北京");
        assertFalse(fail.passed);
        assertTrue(fail.detail.contains("上海"));
        assertTrue(QaEvalEngine.judge("CONTAINS", "{\"keywords\":[\"a\",\"b\"]}", null, "xaxb").passed);
        assertFalse(QaEvalEngine.judge("CONTAINS", null, null, "any").passed);
    }

    @Test
    void judge_not_contains_rejects_forbidden() {
        assertTrue(QaEvalEngine.judge("NOT_CONTAINS", null, "失败|错误", "一切正常").passed);
        assertFalse(QaEvalEngine.judge("NOT_CONTAINS", null, "失败|错误", "请求失败").passed);
        assertTrue(QaEvalEngine.judge("NOT_CONTAINS", "{\"forbidden\":[\"secret\"]}", null, "safe").passed);
    }

    @Test
    void judge_regex_uses_pattern_from_config_or_expected() {
        assertTrue(QaEvalEngine.judge("REGEX", "{\"pattern\":\"\\\\d{3}\"}", null, "code 123").passed);
        assertFalse(QaEvalEngine.judge("REGEX", null, "^ok$", "not ok").passed);
        QaEvalEngine.JudgeResult invalid = QaEvalEngine.judge("REGEX", null, "[unclosed", "x");
        assertFalse(invalid.passed);
        assertTrue(invalid.detail.contains("正则非法"));
    }

    @Test
    void judge_type_normalization_validates_unknown() {
        assertEquals("CONTAINS", QaEvalEngine.normalizeJudgeType(null));
        assertEquals("EXACT", QaEvalEngine.normalizeJudgeType("exact"));
        assertThrows(IllegalArgumentException.class, () -> QaEvalEngine.normalizeJudgeType("LLM"));
    }
}
