package com.zifang.z.qa.admin.engine;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.zifang.z.qa.admin.domain.entity.QaChaosEventDO;
import com.zifang.z.qa.admin.domain.entity.QaChaosExperimentDO;
import com.zifang.z.qa.admin.domain.entity.QaEnvDO;
import com.zifang.z.qa.admin.domain.entity.QaSuiteStepDO;
import com.zifang.z.qa.admin.domain.mapper.QaChaosEventMapper;
import com.zifang.z.qa.admin.domain.mapper.QaChaosExperimentMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiStepExecutorChaosTest {

    private static HttpServer server;
    private static String baseUrl;

    @BeforeAll
    static void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/ok", ex -> respond(ex, 200, "{\"code\":200,\"msg\":\"success\"}"));
        server.createContext("/boom", ex -> respond(ex, 500, "{\"code\":500}"));
        server.setExecutor(null);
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

    private final List<QaChaosEventDO> events = new ArrayList<>();
    private final Map<String, Object> ctx = new HashMap<>();
    private QaEnvDO env;

    @BeforeEach
    void setUp() {
        events.clear();
        ctx.clear();
        env = new QaEnvDO();
        env.setCode("local");
        env.setBaseUrl(baseUrl);
    }

    private QaChaosExperimentDO rule(String code, String pattern, String method, String faultType, String params) {
        QaChaosExperimentDO e = new QaChaosExperimentDO();
        e.setId(1L);
        e.setCode(code);
        e.setName(code);
        e.setTargetPattern(pattern);
        e.setMethod(method);
        e.setFaultType(faultType);
        e.setFaultParams(params);
        e.setRatePercent(100);
        e.setEnabled(1);
        return e;
    }

    private QaSuiteStepDO step(String method, String url) {
        QaSuiteStepDO s = new QaSuiteStepDO();
        s.setStepNo(1);
        s.setStepName("step-1");
        s.setMethod(method);
        s.setUrl(url);
        s.setExecutionMode("api");
        s.setTargetMode("real");
        s.setTimeoutMs(5000);
        s.setRetryCount(0);
        return s;
    }

    private ApiStepExecutor executorWith(List<QaChaosExperimentDO> rules) throws Exception {
        QaChaosExperimentMapper expMapper = (QaChaosExperimentMapper) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class[]{QaChaosExperimentMapper.class},
                (proxy, method, args) -> {
                    if ("selectList".equals(method.getName())) {
                        return rules;
                    }
                    return null;
                });
        QaChaosEventMapper eventMapper = (QaChaosEventMapper) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class[]{QaChaosEventMapper.class},
                (proxy, method, args) -> {
                    if ("insert".equals(method.getName())) {
                        events.add((QaChaosEventDO) args[0]);
                        return 1;
                    }
                    return null;
                });
        ApiStepExecutor executor = new ApiStepExecutor();
        Field expField = ApiStepExecutor.class.getDeclaredField("chaosExperimentMapper");
        expField.setAccessible(true);
        expField.set(executor, expMapper);
        Field evtField = ApiStepExecutor.class.getDeclaredField("chaosEventMapper");
        evtField.setAccessible(true);
        evtField.set(executor, eventMapper);
        return executor;
    }

    @Test
    void http_error_fault_fakes_response_and_records_event() throws Exception {
        ApiStepExecutor executor = executorWith(Collections.singletonList(
                rule("e-err", "/boom", "GET", "HTTP_ERROR", "{\"status\":503,\"body\":\"{\\\"code\\\":503}\"}")));
        QaSuiteStepDO s = step("GET", "/boom");
        s.setAssertRules("{\"status\":200}");

        ApiStepExecutor.StepResult r = executor.execute(s, env, ctx);

        assertEquals(QaStepStatus.FAIL_SYSTEM_ERROR, r.getResult());
        assertEquals(503, r.getResponseStatus().intValue());
        assertEquals("{\"code\":503}", r.getResponseBody());
        assertTrue(r.getErrorMessage().contains("[CHAOS:e-err/HTTP_ERROR]"));
        assertEquals(1, events.size());
        assertEquals("e-err", events.get(0).getExperimentCode());
        assertEquals(1, events.get(0).getStepNo().intValue());
    }

    @Test
    void latency_fault_delays_then_real_request_succeeds() throws Exception {
        ApiStepExecutor executor = executorWith(Collections.singletonList(
                rule("e-lat", "/ok", "*", "LATENCY", "{\"delayMs\":80}")));
        long t0 = System.currentTimeMillis();

        ApiStepExecutor.StepResult r = executor.execute(step("GET", "/ok"), env, ctx);
        long cost = System.currentTimeMillis() - t0;

        assertEquals(QaStepStatus.SUCCESS, r.getResult());
        assertEquals(200, r.getResponseStatus().intValue());
        assertTrue(cost >= 60, "latency fault should delay request, cost=" + cost);
        assertEquals(1, events.size());
        assertEquals("LATENCY", events.get(0).getFaultType());
    }

    @Test
    void timeout_fault_classifies_as_fail_timeout() throws Exception {
        ApiStepExecutor executor = executorWith(Collections.singletonList(
                rule("e-timeout", "/ok", "GET", "TIMEOUT", "{\"delayMs\":5}")));

        ApiStepExecutor.StepResult r = executor.execute(step("GET", "/ok"), env, ctx);

        assertEquals(QaStepStatus.FAIL_TIMEOUT, r.getResult());
        assertTrue(r.getErrorMessage().contains("[CHAOS:e-timeout/TIMEOUT]"));
        assertEquals(1, events.size());
    }

    @Test
    void abort_fault_classifies_as_navigation_failure() throws Exception {
        ApiStepExecutor executor = executorWith(Collections.singletonList(
                rule("e-abort", "/ok", "*", "ABORT", "{}")));

        ApiStepExecutor.StepResult r = executor.execute(step("GET", "/ok"), env, ctx);

        assertEquals(QaStepStatus.FAIL_NAVIGATION, r.getResult());
        assertTrue(r.getErrorMessage().contains("[CHAOS:e-abort/ABORT]"));
        assertEquals(1, events.size());
    }

    @Test
    void unmatched_rule_does_not_inject_or_record() throws Exception {
        ApiStepExecutor executor = executorWith(Collections.singletonList(
                rule("e-other", "/other/*", "GET", "HTTP_ERROR", "{}")));

        ApiStepExecutor.StepResult r = executor.execute(step("GET", "/ok"), env, ctx);

        assertEquals(QaStepStatus.SUCCESS, r.getResult());
        assertTrue(events.isEmpty());
    }

    @Test
    void without_chaos_mappers_executor_keeps_working() {
        ApiStepExecutor executor = new ApiStepExecutor();

        ApiStepExecutor.StepResult r = executor.execute(step("GET", "/ok"), env, ctx);

        assertEquals(QaStepStatus.SUCCESS, r.getResult());
        assertFalse(r.getErrorMessage() != null && r.getErrorMessage().contains("CHAOS"));
    }
}
