package com.zifang.z.qa.test;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.zifang.z.qa.admin.ZQaAdminApplication;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 隔离 H2 库上的 z-qa 真实写入链路验收：HTTP 控制器 -> service -> mapper -> H2。
 */
class QaIsolatedWriteChainTest {

    private static final String H2_URL =
            "jdbc:h2:mem:zqa_isolated;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";

    private static HttpServer targetServer;
    private static String targetBase;
    private static ConfigurableApplicationContext context;
    private static int port;
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Configuration
    @MapperScan(basePackages = "com.zifang.z.qa.admin.domain.mapper", sqlSessionFactoryRef = "sqlSessionFactoryQa")
    static class H2MsgDataSourceConfig {
        @Bean(name = "dataSourceMsg")
        public DataSource dataSourceMsg() {
            JdbcDataSource ds = new JdbcDataSource();
            ds.setURL("jdbc:h2:mem:zqa_msg_isolated;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
                    + ";INIT=RUNSCRIPT FROM 'classpath:z-msg/sql/schema-h2.sql'");
            ds.setUser("sa");
            return ds;
        }

        @Bean(name = "dataSourceQa")
        public DataSource dataSourceQa() {
            JdbcDataSource ds = new JdbcDataSource();
            ds.setURL(H2_URL);
            ds.setUser("sa");
            return ds;
        }

        @Bean(name = "sqlSessionFactoryQa")
        public MybatisSqlSessionFactoryBean sqlSessionFactoryQa(DataSource dataSourceQa) throws Exception {
            MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
            factory.setDataSource(dataSourceQa);
            factory.setMapperLocations(new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:/mapper/**/*.xml"));
            return factory;
        }
    }

    @BeforeAll
    static void start() throws Exception {
        targetServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        targetServer.createContext("/ok", ex -> {
            byte[] body = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, body.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(body);
            }
        });
        targetServer.createContext("/v1/chat/completions", ex -> {
            byte[] body = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"北京 上海 晴天\"}}],\"usage\":{\"total_tokens\":9}}"
                    .getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, body.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(body);
            }
        });
        targetServer.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(8));
        targetServer.start();
        targetBase = "http://127.0.0.1:" + targetServer.getAddress().getPort();

        String ddl = Files.readString(Path.of("src/test/resources/h2-schema.sql"), StandardCharsets.UTF_8);
        try (Connection c = DriverManager.getConnection(H2_URL, "sa", "");
             Statement st = c.createStatement()) {
            for (String stmt : ddl.split(";")) {
                if (!stmt.trim().isEmpty()) {
                    st.execute(stmt);
                }
            }
        }

        SpringApplication app = new SpringApplication(ZQaAdminApplication.class, H2MsgDataSourceConfig.class);
        context = app.run(
                "--server.port=0",
                "--spring.main.banner-mode=off",
                "--z.ext.console.enabled=false",
                "--spring.autoconfigure.exclude=com.zifang.z.qa.web.config.QaModuleDataSource");
        port = ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
        if (targetServer != null) targetServer.stop(0);
    }

    private String base() {
        return "http://127.0.0.1:" + port;
    }

    private HttpResponse<String> request(String method, String path, String json) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base() + path))
                .timeout(Duration.ofSeconds(15));
        if (json == null) {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            b.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
        }
        return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> json(HttpResponse<String> resp) throws Exception {
        assertEquals(200, resp.statusCode(), resp.body());
        return MAPPER.readValue(resp.body(), Map.class);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> content(Map<String, Object> env) {
        assertEquals(Boolean.TRUE, env.get("success"), String.valueOf(env));
        return (Map<String, Object>) env.get("content");
    }

    private static long asLong(Object v) {
        return ((Number) v).longValue();
    }

    @Test
    void load_and_chaos_write_through_http_to_isolated_h2() throws Exception {
        assertEquals(0, ((List<?>) json(request("GET", "/api/qa/load/list", null)).get("content")).size());

        String loadBody = "{\"code\":\"iso-smoke\",\"name\":\"隔离压测\",\"targetUrl\":\"" + targetBase
                + "/ok\",\"method\":\"GET\",\"concurrency\":2,\"durationSec\":1,\"timeoutMs\":2000}";
        long loadId = asLong(json(request("POST", "/api/qa/load/add", loadBody)).get("content"));
        assertTrue(loadId > 0);

        Map<String, Object> load = content(json(request("GET", "/api/qa/load/get?id=" + loadId, null)));
        assertEquals("iso-smoke", load.get("code"));
        assertEquals(targetBase + "/ok", load.get("targetUrl"));

        assertTrue(json(request("POST", "/api/qa/load/toggle?id=" + loadId + "&enabled=false", null))
                .get("success").equals(Boolean.TRUE));
        try (Connection c = DriverManager.getConnection(H2_URL, "sa", "");
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT enabled FROM z_qa_load_test WHERE id=" + loadId)) {
            assertTrue(rs.next());
            assertEquals(0, rs.getInt(1));
        }

        Map<String, Object> run = content(json(request("POST", "/api/qa/load/run?id=" + loadId, null)));
        long runId = asLong(run.get("id"));
        assertTrue(runId > 0);
        String status = String.valueOf(run.get("status"));
        Map<String, Object> finished = null;
        for (int i = 0; i < 80; i++) {
            Map<String, Object> got = json(request("GET", "/api/qa/load/run/get?id=" + runId, null));
            Map<String, Object> runContent = (Map<String, Object>) got.get("content");
            status = String.valueOf(runContent.get("status"));
            if (!"running".equalsIgnoreCase(status)) {
                finished = runContent;
                break;
            }
            Thread.sleep(100);
        }
        assertNotNull(finished, "load run should finish");
        assertFalse("running".equalsIgnoreCase(status));
        assertTrue(asLong(finished.get("totalRequests")) > 0);
        assertEquals("success", finished.get("status"));
        assertTrue(asLong(finished.get("successRequests")) > 0);
        assertEquals(0L, asLong(finished.get("failedRequests")));


        // 011 ⑩ 性能基线对比：第二条 success run 应带基线（同场景上一条 success）
        Map<String, Object> run2 = content(json(request("POST", "/api/qa/load/run?id=" + loadId, null)));
        long runId2 = asLong(run2.get("id"));
        Map<String, Object> finished2 = null;
        for (int i = 0; i < 80; i++) {
            Map<String, Object> got = json(request("GET", "/api/qa/load/run/get?id=" + runId2, null));
            Map<String, Object> runContent = (Map<String, Object>) got.get("content");
            if (!"running".equalsIgnoreCase(String.valueOf(runContent.get("status")))) {
                finished2 = runContent;
                break;
            }
            Thread.sleep(100);
        }
        assertNotNull(finished2, "second load run should finish");
        assertEquals(runId, asLong(finished2.get("baselineRunId")), "基线=同场景第一条 success run");
        assertNotNull(finished2.get("p95DeltaPercent"), "P95 相对基线变化要落列");
        assertNotNull(finished2.get("regression"), "回归标记要落列");

        List<?> runs = (List<?>) json(request("GET", "/api/qa/load/runs?loadTestId=" + loadId, null)).get("content");
        assertEquals(2, runs.size());
        try (Connection c = DriverManager.getConnection(H2_URL, "sa", "");
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT status, total_requests FROM z_qa_load_run WHERE id=" + runId)) {
            assertTrue(rs.next());
            assertEquals("success", rs.getString(1));
            assertTrue(rs.getLong(2) > 0);
        }

        String chaosBody = "{\"code\":\"iso-chaos\",\"name\":\"隔离混沌\",\"targetPattern\":\"" + targetBase
                + "/**\",\"method\":\"GET\",\"faultType\":\"LATENCY\","
                + "\"faultParams\":\"{\\\"delayMs\\\":10}\",\"ratePercent\":100,\"enabled\":0}";
        long chaosId = asLong(json(request("POST", "/api/qa/chaos/add", chaosBody)).get("content"));
        assertTrue(chaosId > 0);
        Map<String, Object> exp = content(json(request("GET", "/api/qa/chaos/get?id=" + chaosId, null)));
        assertEquals("iso-chaos", exp.get("code"));
        assertEquals("LATENCY", exp.get("faultType"));

        assertTrue(json(request("POST", "/api/qa/chaos/toggle?id=" + chaosId + "&enabled=true", null))
                .get("success").equals(Boolean.TRUE));
        try (Connection c = DriverManager.getConnection(H2_URL, "sa", "");
             Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO z_qa_chaos_event(experiment_id, experiment_code, fault_type,"
                    + " target_method, target_url) VALUES (" + chaosId + ", 'iso-chaos', 'LATENCY',"
                    + " 'GET', '" + targetBase + "/ok')");
            try (ResultSet rs = st.executeQuery(
                    "SELECT enabled FROM z_qa_chaos_experiment WHERE id=" + chaosId)) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
        }
        List<?> events = (List<?>) json(request("GET", "/api/qa/chaos/events?experimentId=" + chaosId, null))
                .get("content");
        assertEquals(1, events.size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void eval_write_through_http_to_isolated_h2() throws Exception {
        assertEquals(0, ((List<?>) json(request("GET", "/api/qa/eval/datasets", null)).get("content")).size());

        String dsBody = "{\"code\":\"iso-eval\",\"name\":\"隔离评测\",\"targetUrl\":\"" + targetBase
                + "/v1/chat/completions\",\"model\":\"test-model\",\"promptTemplate\":\"问: {{input}}\","
                + "\"judgeType\":\"CONTAINS\",\"passThreshold\":100,\"maxRegressionDrop\":0,\"timeoutMs\":3000}";
        long dsId = asLong(json(request("POST", "/api/qa/eval/dataset/add", dsBody)).get("content"));
        assertTrue(dsId > 0);

        Map<String, Object> ds = content(json(request("GET", "/api/qa/eval/dataset/get?id=" + dsId, null)));
        assertEquals("iso-eval", ds.get("code"));
        assertEquals("CONTAINS", ds.get("judgeType"));
        assertEquals(100.0, ((Number) ds.get("passThreshold")).doubleValue(), 0.001);

        String caseBody = "{\"datasetId\":" + dsId + ",\"name\":\"天气\",\"inputText\":\"北京天气\","
                + "\"expectedOutput\":\"北京|上海\"}";
        long caseId = asLong(json(request("POST", "/api/qa/eval/case/add", caseBody)).get("content"));
        assertTrue(caseId > 0);
        List<?> cases = (List<?>) json(request("GET", "/api/qa/eval/cases?datasetId=" + dsId, null)).get("content");
        assertEquals(1, cases.size());

        Map<String, Object> run = content(json(request("POST", "/api/qa/eval/run?datasetId=" + dsId
                + "&triggeredBy=iso", null)));
        long runId = asLong(run.get("id"));
        assertTrue(runId > 0);
        assertEquals("running", String.valueOf(run.get("status")).toLowerCase());

        Map<String, Object> finished = null;
        for (int i = 0; i < 80; i++) {
            Map<String, Object> got = content(json(request("GET", "/api/qa/eval/run/get?id=" + runId, null)));
            if (!"running".equalsIgnoreCase(String.valueOf(got.get("status")))) {
                finished = got;
                break;
            }
            Thread.sleep(100);
        }
        assertNotNull(finished, "eval run should finish");
        assertEquals("success", finished.get("status"));
        assertEquals(1L, asLong(finished.get("totalCases")));
        assertEquals(1L, asLong(finished.get("passedCases")));
        assertEquals(0L, asLong(finished.get("failedCases")));
        assertEquals(100.0, ((Number) finished.get("passRate")).doubleValue(), 0.001);
        assertEquals(9L, asLong(finished.get("totalTokens")));
        assertEquals(0L, asLong(finished.get("regression")));

        List<?> results = (List<?>) json(request("GET", "/api/qa/eval/results?runId=" + runId, null)).get("content");
        assertEquals(1, results.size());
        Map<String, Object> r0 = (Map<String, Object>) results.get(0);
        assertEquals(1L, asLong(r0.get("passed")));
        assertEquals("北京 上海 晴天", r0.get("actualOutput"));

        try (Connection c = DriverManager.getConnection(H2_URL, "sa", "");
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT status, passed_cases FROM z_qa_eval_run WHERE id=" + runId)) {
            assertTrue(rs.next());
            assertEquals("success", rs.getString(1));
            assertEquals(1, rs.getInt(2));
        }
    }
}
