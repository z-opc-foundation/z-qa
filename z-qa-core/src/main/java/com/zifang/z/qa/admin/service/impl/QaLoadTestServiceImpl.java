package com.zifang.z.qa.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.util.json.JsonUtil;
import com.zifang.z.meta.api.annotation.BizMethod;
import com.zifang.z.qa.admin.domain.entity.QaLoadRunDO;
import com.zifang.z.qa.admin.domain.entity.QaLoadTestDO;
import com.zifang.z.qa.admin.domain.mapper.QaLoadRunMapper;
import com.zifang.z.qa.admin.domain.mapper.QaLoadTestMapper;
import com.zifang.z.qa.admin.engine.QaLoadEngine;
import com.zifang.z.qa.admin.service.QaLoadTestService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 压测服务实现：场景 CRUD + 校验 + 异步触发执行 + 运行记录查询/中止。
 */
@Service
public class QaLoadTestServiceImpl implements QaLoadTestService {

    private static final Logger log = LogManager.getLogger(QaLoadTestServiceImpl.class);

    private static final Set<String> METHODS = new HashSet<>(
            Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS"));

    @Autowired
    private QaLoadTestMapper loadTestMapper;
    @Autowired
    private QaLoadRunMapper loadRunMapper;

    private final Map<Long, AtomicBoolean> abortFlags = new ConcurrentHashMap<>();
    private final AtomicInteger runSeq = new AtomicInteger();
    private final AtomicInteger threadSeq = new AtomicInteger();
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "qa-load-runner-" + threadSeq.incrementAndGet());
        t.setDaemon(true);
        return t;
    });

    @Override
    @BizMethod(name = "listLoadTests", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public List<QaLoadTestDO> list(String keyword) {
        QueryWrapper<QaLoadTestDO> q = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            q.and(w -> w.like("name", kw).or().like("code", kw).or().like("target_url", kw));
        }
        q.orderByDesc("gmt_create").orderByDesc("id");
        return loadTestMapper.selectList(q);
    }

    @Override
    @BizMethod(name = "getLoadTest", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public QaLoadTestDO get(Long id) {
        return id == null ? null : loadTestMapper.selectById(id);
    }

    @Override
    @BizMethod(name = "createLoadTest", module = "z-qa", description = "", operation = BizMethod.Operation.CREATE)
    public Long create(QaLoadTestDO loadTest) {
        if (loadTest == null) {
            throw new IllegalArgumentException("请求体为空");
        }
        normalize(loadTest);
        assertCodeUnique(loadTest.getCode(), null);
        Date now = new Date();
        loadTest.setId(null);
        loadTest.setGmtCreate(now);
        loadTest.setGmtModified(now);
        loadTestMapper.insert(loadTest);
        return loadTest.getId();
    }

    @Override
    @BizMethod(name = "updateLoadTest", module = "z-qa", description = "", operation = BizMethod.Operation.UPDATE)
    public void update(QaLoadTestDO loadTest) {
        if (loadTest == null || loadTest.getId() == null) {
            throw new IllegalArgumentException("id 必传");
        }
        QaLoadTestDO old = loadTestMapper.selectById(loadTest.getId());
        if (old == null) {
            throw new IllegalArgumentException("压测场景不存在: " + loadTest.getId());
        }
        normalize(loadTest);
        assertCodeUnique(loadTest.getCode(), loadTest.getId());
        loadTest.setGmtCreate(old.getGmtCreate());
        loadTest.setGmtModified(new Date());
        loadTestMapper.updateById(loadTest);
    }

    @Override
    @BizMethod(name = "deleteLoadTest", module = "z-qa", description = "", operation = BizMethod.Operation.DELETE)
    public boolean delete(Long id) {
        return id != null && loadTestMapper.deleteById(id) > 0;
    }

    @Override
    @BizMethod(name = "toggleLoadTest", module = "z-qa", description = "", operation = BizMethod.Operation.ACTION)
    public boolean toggle(Long id, boolean enabled) {
        QaLoadTestDO t = id == null ? null : loadTestMapper.selectById(id);
        if (t == null) {
            return false;
        }
        t.setEnabled(enabled ? 1 : 0);
        t.setGmtModified(new Date());
        loadTestMapper.updateById(t);
        return true;
    }

    @Override
    @BizMethod(name = "triggerLoadTest", module = "z-qa", description = "", operation = BizMethod.Operation.ACTION)
    public QaLoadRunDO trigger(Long id, String triggeredBy) {
        QaLoadTestDO test = id == null ? null : loadTestMapper.selectById(id);
        if (test == null) {
            throw new IllegalArgumentException("压测场景不存在: " + id);
        }
        Date now = new Date();
        QaLoadRunDO run = new QaLoadRunDO();
        run.setLoadTestId(test.getId());
        run.setRunCode(nextRunCode(now));
        run.setStatus("running");
        run.setTargetUrl(test.getTargetUrl());
        run.setMethod(test.getMethod());
        run.setConcurrency(test.getConcurrency());
        run.setDurationSec(test.getDurationSec());
        run.setStartedAt(now);
        run.setTriggeredBy(triggeredBy == null || triggeredBy.trim().isEmpty() ? "manual" : triggeredBy.trim());
        run.setGmtCreate(now);
        QaLoadRunDO baseline = findBaselineRun(test.getId(), null);
        if (baseline != null) {
            run.setBaselineRunId(baseline.getId());
            run.setBaselineP95Ms(baseline.getP95Ms());
            run.setBaselineQps(baseline.getQps());
        }
        loadRunMapper.insert(run);

        final Long runId = run.getId();
        final AtomicBoolean abort = new AtomicBoolean(false);
        abortFlags.put(runId, abort);
        executor.submit(() -> executeRun(test, run, abort));
        return run;
    }

    @Override
    @BizMethod(name = "abortLoadRun", module = "z-qa", description = "", operation = BizMethod.Operation.ACTION)
    public boolean abortRun(Long runId) {
        if (runId == null) {
            return false;
        }
        AtomicBoolean flag = abortFlags.computeIfPresent(runId, (k, v) -> {
            v.set(true);
            return v;
        });
        if (flag != null) {
            return true;
        }
        // 不在本实例运行中：若仍是 running，直接落 cancelled，避免悬挂
        QaLoadRunDO run = loadRunMapper.selectById(runId);
        if (run == null || !"running".equalsIgnoreCase(run.getStatus())) {
            return false;
        }
        run.setStatus("cancelled");
        run.setFinishedAt(new Date());
        loadRunMapper.updateById(run);
        return true;
    }

    @Override
    @BizMethod(name = "listLoadRuns", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public List<QaLoadRunDO> listRuns(Long loadTestId, Integer limit) {
        int lim = limit == null ? 50 : Math.max(1, Math.min(200, limit));
        QueryWrapper<QaLoadRunDO> q = new QueryWrapper<>();
        if (loadTestId != null) {
            q.eq("load_test_id", loadTestId);
        }
        q.orderByDesc("id").last("LIMIT " + lim);
        return loadRunMapper.selectList(q);
    }

    @Override
    @BizMethod(name = "getLoadRun", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public QaLoadRunDO getRun(Long runId) {
        return runId == null ? null : loadRunMapper.selectById(runId);
    }

    private void executeRun(QaLoadTestDO test, QaLoadRunDO run, AtomicBoolean abort) {
        Long runId = run.getId();
        long t0 = System.currentTimeMillis();
        try {
            QaLoadEngine.LoadSpec spec = new QaLoadEngine.LoadSpec();
            spec.url = test.getTargetUrl();
            spec.method = test.getMethod();
            spec.headersJson = test.getHeadersJson();
            spec.body = test.getBody();
            spec.concurrency = test.getConcurrency();
            spec.durationSec = test.getDurationSec();
            spec.rampSec = test.getRampSec();
            spec.timeoutMs = test.getTimeoutMs();
            spec.expectedStatus = test.getExpectedStatus();

            QaLoadEngine.LoadStats stats = QaLoadEngine.run(spec, abort::get);
            applyStats(run, stats);
            run.setElapsedMs(System.currentTimeMillis() - t0);
            if (abort.get()) {
                run.setStatus("cancelled");
            } else {
                run.setStatus(isPassed(test, stats) ? "success" : "failed");
                compareWithBaseline(test, run);
            }
        } catch (Exception e) {
            log.error("load run failed: runId={}, testId={}", runId, test.getId(), e);
            run.setStatus("failed");
            run.setElapsedMs(System.currentTimeMillis() - t0);
            List<String> samples = new ArrayList<>();
            samples.add("engine error: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            run.setErrorSamples(JsonUtil.toJson(samples));
        } finally {
            run.setFinishedAt(new Date());
            try {
                loadRunMapper.updateById(run);
            } catch (Exception ex) {
                log.error("load run result write-back failed: runId={}", runId, ex);
            }
            abortFlags.remove(runId);
        }
    }

    /** 同场景上一条成功运行作为性能基线（excludeRunId 供结果重算用，可空）。 */
    private QaLoadRunDO findBaselineRun(Long loadTestId, Long excludeRunId) {
        QueryWrapper<QaLoadRunDO> q = new QueryWrapper<>();
        q.eq("load_test_id", loadTestId)
                .eq("status", "success")
                .isNotNull("p95_ms");
        if (excludeRunId != null) {
            q.ne("id", excludeRunId);
        }
        q.orderByDesc("id").last("LIMIT 1");
        return loadRunMapper.selectOne(q);
    }

    /**
     * 基线对比（011 ⑩ 性能基线）：p95 涨幅 / qps 跌幅按场景阈值判 regression；
     * 对比只做标记不改原闸门结论 —— status 仍由 maxErrorRate / maxP95 决定。
     */
    private void compareWithBaseline(QaLoadTestDO test, QaLoadRunDO run) {
        try {
            if (run.getP95Ms() == null) {
                return;
            }
            QaLoadRunDO baseline = findBaselineRun(run.getLoadTestId(), run.getId());
            if (baseline == null) {
                run.setRegression(0);
                return;
            }
            run.setBaselineRunId(baseline.getId());
            run.setBaselineP95Ms(baseline.getP95Ms());
            run.setBaselineQps(baseline.getQps());
            double allowIncrease = test.getBaselineMaxP95IncreasePercent() == null
                    ? 20.0 : test.getBaselineMaxP95IncreasePercent();
            if (baseline.getP95Ms() != null && baseline.getP95Ms() > 0) {
                double delta = (run.getP95Ms() - baseline.getP95Ms()) * 100.0 / baseline.getP95Ms();
                run.setP95DeltaPercent(round2(delta));
            }
            if (baseline.getQps() != null && baseline.getQps() > 0 && run.getQps() != null) {
                double delta = (run.getQps() - baseline.getQps()) * 100.0 / baseline.getQps();
                run.setQpsDeltaPercent(round2(delta));
            }
            double p95Delta = run.getP95DeltaPercent() == null ? 0.0 : run.getP95DeltaPercent();
            double qpsDelta = run.getQpsDeltaPercent() == null
                    ? (run.getQps() == null ? 0.0 : 0.0) : run.getQpsDeltaPercent();
            run.setRegression(p95Delta > allowIncrease || qpsDelta < -Math.abs(allowIncrease) ? 1 : 0);
        } catch (Exception e) {
            log.warn("load baseline compare failed: runId={}, err={}", run.getId(), e.toString());
            run.setRegression(run.getRegression() == null ? 0 : run.getRegression());
        }
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private void applyStats(QaLoadRunDO run, QaLoadEngine.LoadStats stats) {
        run.setTotalRequests(stats.totalRequests);
        run.setSuccessRequests(stats.successRequests);
        run.setFailedRequests(stats.failedRequests);
        run.setErrorRate(stats.errorRate);
        run.setAvgMs(stats.avgMs);
        run.setMinMs(stats.minMs);
        run.setMaxMs(stats.maxMs);
        run.setP50Ms(stats.p50Ms);
        run.setP95Ms(stats.p95Ms);
        run.setP99Ms(stats.p99Ms);
        run.setQps(stats.qps);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Map.Entry<Integer, Long> e : stats.statusCounts.entrySet()) {
            counts.put(String.valueOf(e.getKey()), e.getValue());
        }
        run.setStatusCounts(JsonUtil.toJson(counts));
        run.setErrorSamples(JsonUtil.toJson(stats.errorSamples));
    }

    private boolean isPassed(QaLoadTestDO test, QaLoadEngine.LoadStats stats) {
        if (stats.totalRequests <= 0) {
            return false;
        }
        double threshold = test.getMaxErrorRatePercent() == null ? 1.0 : test.getMaxErrorRatePercent();
        double rawErrorRate = stats.failedRequests * 100.0 / stats.totalRequests;
        if (rawErrorRate > threshold) {
            return false;
        }
        return test.getMaxP95Ms() == null || stats.p95Ms <= test.getMaxP95Ms();
    }

    private void normalize(QaLoadTestDO t) {
        if (t.getCode() == null || t.getCode().trim().isEmpty()) {
            throw new IllegalArgumentException("code 必填");
        }
        if (t.getName() == null || t.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("name 必填");
        }
        if (t.getTargetUrl() == null || t.getTargetUrl().trim().isEmpty()) {
            throw new IllegalArgumentException("targetUrl 必填");
        }
        t.setCode(t.getCode().trim());
        t.setName(t.getName().trim());
        t.setTargetUrl(t.getTargetUrl().trim());
        if (!t.getTargetUrl().startsWith("http://") && !t.getTargetUrl().startsWith("https://")) {
            throw new IllegalArgumentException("targetUrl 必须以 http:// 或 https:// 开头");
        }
        String method = t.getMethod() == null || t.getMethod().trim().isEmpty()
                ? "GET" : t.getMethod().trim().toUpperCase(Locale.ROOT);
        if (!METHODS.contains(method)) {
            throw new IllegalArgumentException("method 仅支持 GET/POST/PUT/DELETE/PATCH/HEAD/OPTIONS");
        }
        t.setMethod(method);
        int concurrency = t.getConcurrency() == null ? 10 : t.getConcurrency();
        if (concurrency < 1 || concurrency > 500) {
            throw new IllegalArgumentException("concurrency 需在 1..500 之间");
        }
        int durationSec = t.getDurationSec() == null ? 10 : t.getDurationSec();
        if (durationSec < 1 || durationSec > 3600) {
            throw new IllegalArgumentException("durationSec 需在 1..3600 之间");
        }
        int rampSec = t.getRampSec() == null ? 0 : t.getRampSec();
        if (rampSec < 0 || rampSec > durationSec) {
            throw new IllegalArgumentException("rampSec 需在 0..durationSec 之间");
        }
        int timeoutMs = t.getTimeoutMs() == null ? 5000 : t.getTimeoutMs();
        if (timeoutMs < 100 || timeoutMs > 120000) {
            throw new IllegalArgumentException("timeoutMs 需在 100..120000 之间");
        }
        if (t.getExpectedStatus() != null && (t.getExpectedStatus() < 100 || t.getExpectedStatus() > 599)) {
            throw new IllegalArgumentException("expectedStatus 需在 100..599 之间");
        }
        double maxErr = t.getMaxErrorRatePercent() == null ? 1.0 : t.getMaxErrorRatePercent();
        if (maxErr < 0 || maxErr > 100) {
            throw new IllegalArgumentException("maxErrorRatePercent 需在 0..100 之间");
        }
        if (t.getMaxP95Ms() != null && t.getMaxP95Ms() < 1) {
            throw new IllegalArgumentException("maxP95Ms 需大于 0");
        }
        if (t.getHeadersJson() != null && !t.getHeadersJson().trim().isEmpty()) {
            try {
                JsonUtil.parseObject(t.getHeadersJson());
            } catch (Exception e) {
                throw new IllegalArgumentException("headersJson 不是合法 JSON 对象: " + e.getMessage());
            }
        }
        t.setConcurrency(concurrency);
        t.setDurationSec(durationSec);
        t.setRampSec(rampSec);
        t.setTimeoutMs(timeoutMs);
        t.setMaxErrorRatePercent(maxErr);
        if (t.getEnabled() == null) {
            t.setEnabled(1);
        }
        t.setEnabled(t.getEnabled() == 0 ? 0 : 1);
    }

    private void assertCodeUnique(String code, Long excludeId) {
        QueryWrapper<QaLoadTestDO> q = new QueryWrapper<QaLoadTestDO>().eq("code", code);
        if (excludeId != null) {
            q.ne("id", excludeId);
        }
        Long count = loadTestMapper.selectCount(q);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("code 已存在: " + code);
        }
    }

    private String nextRunCode(Date now) {
        String ts = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(now);
        int seq = Math.floorMod(runSeq.incrementAndGet(), 10000);
        return String.format("LOAD-%s-%04d", ts, seq);
    }
}
