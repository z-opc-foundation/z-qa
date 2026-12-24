package com.zifang.z.qa.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.util.json.JsonUtil;
import com.zifang.z.meta.api.annotation.BizMethod;
import com.zifang.z.qa.admin.domain.entity.QaEvalCaseDO;
import com.zifang.z.qa.admin.domain.entity.QaEvalDatasetDO;
import com.zifang.z.qa.admin.domain.entity.QaEvalResultDO;
import com.zifang.z.qa.admin.domain.entity.QaEvalRunDO;
import com.zifang.z.qa.admin.domain.mapper.QaEvalCaseMapper;
import com.zifang.z.qa.admin.domain.mapper.QaEvalDatasetMapper;
import com.zifang.z.qa.admin.domain.mapper.QaEvalResultMapper;
import com.zifang.z.qa.admin.domain.mapper.QaEvalRunMapper;
import com.zifang.z.qa.admin.engine.QaEvalEngine;
import com.zifang.z.qa.admin.service.QaEvalService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * LLM 评测回归服务实现（011 ⑦）：评测集/用例 CRUD + 校验 + 异步触发回归 + 运行记录查询。
 *
 * <p>回归判据：通过率 = passed / total * 100；与最近一次基线运行（同评测集的上一条非取消运行）比，
 * 通过率跌幅超过 {@code maxRegressionDrop} 个百分点即记 regression=1，并在 {@code regressed_cases}
 * 列出「基线通过、本次未通过」的用例。状态 success 需通过率 ≥ {@code passThreshold} 且无回归。</p>
 */
@Service
public class QaEvalServiceImpl implements QaEvalService {

    private static final Logger log = LogManager.getLogger(QaEvalServiceImpl.class);

    private static final int OUTPUT_STORE_MAX = 8000;

    @Autowired
    private QaEvalDatasetMapper datasetMapper;
    @Autowired
    private QaEvalCaseMapper caseMapper;
    @Autowired
    private QaEvalRunMapper runMapper;
    @Autowired
    private QaEvalResultMapper resultMapper;

    private final Map<Long, AtomicBoolean> abortFlags = new ConcurrentHashMap<>();
    private final AtomicInteger runSeq = new AtomicInteger();
    private final AtomicInteger threadSeq = new AtomicInteger();
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "qa-eval-runner-" + threadSeq.incrementAndGet());
        t.setDaemon(true);
        return t;
    });

    // ---------------------------------------------------------------
    // 评测集
    // ---------------------------------------------------------------

    @Override
    @BizMethod(name = "listEvalDatasets", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public List<QaEvalDatasetDO> listDatasets(String keyword) {
        QueryWrapper<QaEvalDatasetDO> q = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            q.and(w -> w.like("name", kw).or().like("code", kw).or().like("target_url", kw));
        }
        q.orderByDesc("gmt_create").orderByDesc("id");
        return datasetMapper.selectList(q);
    }

    @Override
    @BizMethod(name = "getEvalDataset", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public QaEvalDatasetDO getDataset(Long id) {
        return id == null ? null : datasetMapper.selectById(id);
    }

    @Override
    @BizMethod(name = "createEvalDataset", module = "z-qa", description = "", operation = BizMethod.Operation.CREATE)
    public Long createDataset(QaEvalDatasetDO dataset) {
        if (dataset == null) {
            throw new IllegalArgumentException("请求体为空");
        }
        normalizeDataset(dataset);
        assertCodeUnique(dataset.getCode(), null);
        Date now = new Date();
        dataset.setId(null);
        dataset.setGmtCreate(now);
        dataset.setGmtModified(now);
        datasetMapper.insert(dataset);
        return dataset.getId();
    }

    @Override
    @BizMethod(name = "updateEvalDataset", module = "z-qa", description = "", operation = BizMethod.Operation.UPDATE)
    public void updateDataset(QaEvalDatasetDO dataset) {
        if (dataset == null || dataset.getId() == null) {
            throw new IllegalArgumentException("id 必传");
        }
        QaEvalDatasetDO old = datasetMapper.selectById(dataset.getId());
        if (old == null) {
            throw new IllegalArgumentException("评测集不存在: " + dataset.getId());
        }
        normalizeDataset(dataset);
        assertCodeUnique(dataset.getCode(), dataset.getId());
        dataset.setGmtCreate(old.getGmtCreate());
        dataset.setGmtModified(new Date());
        datasetMapper.updateById(dataset);
    }

    @Override
    @BizMethod(name = "deleteEvalDataset", module = "z-qa", description = "", operation = BizMethod.Operation.DELETE)
    public boolean deleteDataset(Long id) {
        return id != null && datasetMapper.deleteById(id) > 0;
    }

    @Override
    @BizMethod(name = "toggleEvalDataset", module = "z-qa", description = "", operation = BizMethod.Operation.ACTION)
    public boolean toggleDataset(Long id, boolean enabled) {
        QaEvalDatasetDO d = id == null ? null : datasetMapper.selectById(id);
        if (d == null) {
            return false;
        }
        d.setEnabled(enabled ? 1 : 0);
        d.setGmtModified(new Date());
        datasetMapper.updateById(d);
        return true;
    }

    // ---------------------------------------------------------------
    // 用例
    // ---------------------------------------------------------------

    @Override
    @BizMethod(name = "listEvalCases", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public List<QaEvalCaseDO> listCases(Long datasetId, String keyword) {
        QueryWrapper<QaEvalCaseDO> q = new QueryWrapper<>();
        if (datasetId != null) {
            q.eq("dataset_id", datasetId);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            q.and(w -> w.like("name", kw).or().like("input_text", kw));
        }
        q.orderByDesc("id").last("LIMIT 1000");
        return caseMapper.selectList(q);
    }

    @Override
    @BizMethod(name = "getEvalCase", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public QaEvalCaseDO getCase(Long id) {
        return id == null ? null : caseMapper.selectById(id);
    }

    @Override
    @BizMethod(name = "createEvalCase", module = "z-qa", description = "", operation = BizMethod.Operation.CREATE)
    public Long createCase(QaEvalCaseDO evalCase) {
        if (evalCase == null) {
            throw new IllegalArgumentException("请求体为空");
        }
        normalizeCase(evalCase);
        Date now = new Date();
        evalCase.setId(null);
        evalCase.setGmtCreate(now);
        evalCase.setGmtModified(now);
        caseMapper.insert(evalCase);
        return evalCase.getId();
    }

    @Override
    @BizMethod(name = "updateEvalCase", module = "z-qa", description = "", operation = BizMethod.Operation.UPDATE)
    public void updateCase(QaEvalCaseDO evalCase) {
        if (evalCase == null || evalCase.getId() == null) {
            throw new IllegalArgumentException("id 必传");
        }
        QaEvalCaseDO old = caseMapper.selectById(evalCase.getId());
        if (old == null) {
            throw new IllegalArgumentException("评测用例不存在: " + evalCase.getId());
        }
        normalizeCase(evalCase);
        evalCase.setGmtCreate(old.getGmtCreate());
        evalCase.setGmtModified(new Date());
        caseMapper.updateById(evalCase);
    }

    @Override
    @BizMethod(name = "deleteEvalCase", module = "z-qa", description = "", operation = BizMethod.Operation.DELETE)
    public boolean deleteCase(Long id) {
        return id != null && caseMapper.deleteById(id) > 0;
    }

    // ---------------------------------------------------------------
    // 运行
    // ---------------------------------------------------------------

    @Override
    @BizMethod(name = "triggerEvalRun", module = "z-qa", description = "", operation = BizMethod.Operation.ACTION)
    public QaEvalRunDO trigger(Long datasetId, String triggeredBy) {
        QaEvalDatasetDO dataset = datasetId == null ? null : datasetMapper.selectById(datasetId);
        if (dataset == null) {
            throw new IllegalArgumentException("评测集不存在: " + datasetId);
        }
        QueryWrapper<QaEvalCaseDO> cq = new QueryWrapper<QaEvalCaseDO>()
                .eq("dataset_id", datasetId)
                .eq("enabled", 1)
                .orderByAsc("id");
        List<QaEvalCaseDO> cases = caseMapper.selectList(cq);
        if (cases == null || cases.isEmpty()) {
            throw new IllegalArgumentException("评测集没有启用的用例: " + datasetId);
        }
        QaEvalRunDO baseline = findBaseline(datasetId);
        Date now = new Date();
        QaEvalRunDO run = new QaEvalRunDO();
        run.setDatasetId(dataset.getId());
        run.setRunCode(nextRunCode(now));
        run.setStatus("running");
        run.setModel(dataset.getModel());
        run.setPromptSnapshot(dataset.getPromptTemplate());
        run.setPassThreshold(dataset.getPassThreshold());
        run.setTotalCases(cases.size());
        run.setPassedCases(0);
        run.setFailedCases(0);
        run.setErrorCases(0);
        if (baseline != null) {
            run.setBaselineRunId(baseline.getId());
            run.setBaselinePassRate(baseline.getPassRate());
        }
        run.setStartedAt(now);
        run.setTriggeredBy(triggeredBy == null || triggeredBy.trim().isEmpty() ? "manual" : triggeredBy.trim());
        run.setGmtCreate(now);
        runMapper.insert(run);

        final Long runId = run.getId();
        final AtomicBoolean abort = new AtomicBoolean(false);
        abortFlags.put(runId, abort);
        executor.submit(() -> executeRun(dataset, cases, baseline, run, abort));
        return run;
    }

    @Override
    @BizMethod(name = "abortEvalRun", module = "z-qa", description = "", operation = BizMethod.Operation.ACTION)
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
        QaEvalRunDO run = runMapper.selectById(runId);
        if (run == null || !"running".equalsIgnoreCase(run.getStatus())) {
            return false;
        }
        run.setStatus("cancelled");
        run.setFinishedAt(new Date());
        runMapper.updateById(run);
        return true;
    }

    @Override
    @BizMethod(name = "listEvalRuns", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public List<QaEvalRunDO> listRuns(Long datasetId, Integer limit) {
        int lim = limit == null ? 50 : Math.max(1, Math.min(200, limit));
        QueryWrapper<QaEvalRunDO> q = new QueryWrapper<>();
        if (datasetId != null) {
            q.eq("dataset_id", datasetId);
        }
        q.orderByDesc("id").last("LIMIT " + lim);
        return runMapper.selectList(q);
    }

    @Override
    @BizMethod(name = "getEvalRun", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public QaEvalRunDO getRun(Long runId) {
        return runId == null ? null : runMapper.selectById(runId);
    }

    @Override
    @BizMethod(name = "listEvalResults", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public List<QaEvalResultDO> listResults(Long runId, Integer limit) {
        if (runId == null) {
            return new ArrayList<>();
        }
        int lim = limit == null ? 500 : Math.max(1, Math.min(1000, limit));
        QueryWrapper<QaEvalResultDO> q = new QueryWrapper<QaEvalResultDO>()
                .eq("run_id", runId)
                .orderByAsc("id")
                .last("LIMIT " + lim);
        return resultMapper.selectList(q);
    }

    // ---------------------------------------------------------------
    // 执行
    // ---------------------------------------------------------------

    private void executeRun(QaEvalDatasetDO dataset, List<QaEvalCaseDO> cases, QaEvalRunDO baseline,
                            QaEvalRunDO run, AtomicBoolean abort) {
        Long runId = run.getId();
        long t0 = System.currentTimeMillis();
        int passed = 0;
        int failed = 0;
        int errors = 0;
        long totalLatency = 0;
        long totalTokens = 0;
        List<QaEvalResultDO> results = new ArrayList<>();
        try {
            QaEvalEngine.ChatSpec spec = new QaEvalEngine.ChatSpec();
            spec.targetUrl = dataset.getTargetUrl();
            spec.model = dataset.getModel();
            spec.headersJson = dataset.getHeadersJson();
            spec.promptTemplate = dataset.getPromptTemplate();
            spec.timeoutMs = dataset.getTimeoutMs();
            String judgeType = QaEvalEngine.normalizeJudgeType(dataset.getJudgeType());

            for (QaEvalCaseDO c : cases) {
                if (abort.get()) {
                    break;
                }
                QaEvalEngine.ChatResponse chat = QaEvalEngine.chat(spec, c.getInputText());
                QaEvalResultDO r = new QaEvalResultDO();
                r.setRunId(runId);
                r.setCaseId(c.getId());
                r.setCaseName(c.getName());
                r.setInputText(c.getInputText());
                r.setExpectedOutput(c.getExpectedOutput());
                r.setLatencyMs(chat.latencyMs);
                r.setTokens(chat.tokens);
                r.setGmtCreate(new Date());
                totalLatency += chat.latencyMs;
                totalTokens += chat.tokens;
                if (!chat.ok) {
                    r.setPassed(0);
                    r.setErrorMessage(chat.error);
                    r.setActualOutput(truncate(chat.content, OUTPUT_STORE_MAX));
                    errors++;
                } else {
                    String config = c.getJudgeConfig() != null && !c.getJudgeConfig().trim().isEmpty()
                            ? c.getJudgeConfig() : dataset.getJudgeConfig();
                    QaEvalEngine.JudgeResult judge = QaEvalEngine.judge(judgeType, config,
                            c.getExpectedOutput(), chat.content);
                    r.setActualOutput(truncate(chat.content, OUTPUT_STORE_MAX));
                    r.setPassed(judge.passed ? 1 : 0);
                    r.setScore(judge.score);
                    r.setJudgeDetail(judge.detail);
                    if (judge.passed) {
                        passed++;
                    } else {
                        failed++;
                    }
                }
                resultMapper.insert(r);
                results.add(r);
                run.setPassedCases(passed);
                run.setFailedCases(failed);
                run.setErrorCases(errors);
                try {
                    runMapper.updateById(run);
                } catch (Exception ignore) {
                    // 进度回写失败不阻断评测
                }
            }

            int total = results.size();
            double passRate = total == 0 ? 0.0 : round2(passed * 100.0 / total);
            double threshold = dataset.getPassThreshold() == null ? 80.0 : dataset.getPassThreshold();
            double drop = dataset.getMaxRegressionDrop() == null ? 0.0 : dataset.getMaxRegressionDrop();
            Double delta = null;
            int regression = 0;
            if (baseline != null && baseline.getPassRate() != null) {
                delta = round2(passRate - baseline.getPassRate());
                if (delta < -drop) {
                    regression = 1;
                }
            }
            List<Map<String, Object>> regressed = regression == 1
                    ? findRegressedCases(baseline, results) : new ArrayList<>();

            run.setTotalCases(total);
            run.setPassedCases(passed);
            run.setFailedCases(failed);
            run.setErrorCases(errors);
            run.setPassRate(passRate);
            run.setPassThreshold(threshold);
            run.setPassRateDelta(delta);
            run.setRegression(regression);
            run.setRegressedCases(JsonUtil.toJson(regressed));
            run.setAvgLatencyMs(total == 0 ? 0.0 : round2(totalLatency * 1.0 / total));
            run.setTotalTokens(totalTokens);
            run.setElapsedMs(System.currentTimeMillis() - t0);
            if (abort.get()) {
                run.setStatus("cancelled");
            } else {
                run.setStatus(passRate >= threshold && regression == 0 ? "success" : "failed");
            }
        } catch (Exception e) {
            log.error("eval run failed: runId={}, datasetId={}", runId, dataset.getId(), e);
            run.setStatus("failed");
            run.setElapsedMs(System.currentTimeMillis() - t0);
            List<String> msg = new ArrayList<>();
            msg.add("engine error: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            run.setRegressedCases(JsonUtil.toJson(msg));
        } finally {
            run.setFinishedAt(new Date());
            try {
                runMapper.updateById(run);
            } catch (Exception ex) {
                log.error("eval run result write-back failed: runId={}", runId, ex);
            }
            abortFlags.remove(runId);
        }
    }

    private List<Map<String, Object>> findRegressedCases(QaEvalRunDO baseline, List<QaEvalResultDO> current) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (baseline == null || baseline.getId() == null) {
            return out;
        }
        QueryWrapper<QaEvalResultDO> bq = new QueryWrapper<QaEvalResultDO>()
                .eq("run_id", baseline.getId())
                .last("LIMIT 1000");
        List<QaEvalResultDO> baselineResults = resultMapper.selectList(bq);
        if (baselineResults == null || baselineResults.isEmpty()) {
            return out;
        }
        Set<Long> passedBefore = new HashSet<>();
        Map<Long, String> nameBefore = new LinkedHashMap<>();
        for (QaEvalResultDO br : baselineResults) {
            if (br.getCaseId() != null) {
                nameBefore.put(br.getCaseId(), br.getCaseName());
                if (br.getPassed() != null && br.getPassed() == 1) {
                    passedBefore.add(br.getCaseId());
                }
            }
        }
        for (QaEvalResultDO cr : current) {
            if (cr.getCaseId() != null && passedBefore.contains(cr.getCaseId())
                    && (cr.getPassed() == null || cr.getPassed() != 1)) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("caseId", cr.getCaseId());
                item.put("caseName", cr.getCaseName() != null ? cr.getCaseName() : nameBefore.get(cr.getCaseId()));
                out.add(item);
            }
        }
        return out;
    }

    private QaEvalRunDO findBaseline(Long datasetId) {
        QueryWrapper<QaEvalRunDO> q = new QueryWrapper<QaEvalRunDO>()
                .eq("dataset_id", datasetId)
                .in("status", "success", "failed")
                .isNotNull("pass_rate")
                .orderByDesc("id")
                .last("LIMIT 1");
        return runMapper.selectOne(q);
    }

    // ---------------------------------------------------------------
    // 规整与校验
    // ---------------------------------------------------------------

    private void normalizeDataset(QaEvalDatasetDO d) {
        if (d.getCode() == null || d.getCode().trim().isEmpty()) {
            throw new IllegalArgumentException("code 必填");
        }
        if (d.getName() == null || d.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("name 必填");
        }
        if (d.getTargetUrl() == null || d.getTargetUrl().trim().isEmpty()) {
            throw new IllegalArgumentException("targetUrl 必填");
        }
        d.setCode(d.getCode().trim());
        d.setName(d.getName().trim());
        d.setTargetUrl(d.getTargetUrl().trim());
        if (!d.getTargetUrl().startsWith("http://") && !d.getTargetUrl().startsWith("https://")) {
            throw new IllegalArgumentException("targetUrl 必须以 http:// 或 https:// 开头");
        }
        d.setJudgeType(QaEvalEngine.normalizeJudgeType(d.getJudgeType()));
        double threshold = d.getPassThreshold() == null ? 80.0 : d.getPassThreshold();
        if (threshold < 0 || threshold > 100) {
            throw new IllegalArgumentException("passThreshold 需在 0..100 之间（通过率百分比）");
        }
        d.setPassThreshold(threshold);
        double drop = d.getMaxRegressionDrop() == null ? 0.0 : d.getMaxRegressionDrop();
        if (drop < 0 || drop > 100) {
            throw new IllegalArgumentException("maxRegressionDrop 需在 0..100 之间（百分点）");
        }
        d.setMaxRegressionDrop(drop);
        int timeoutMs = d.getTimeoutMs() == null ? 30000 : d.getTimeoutMs();
        if (timeoutMs < 100 || timeoutMs > 120000) {
            throw new IllegalArgumentException("timeoutMs 需在 100..120000 之间");
        }
        d.setTimeoutMs(timeoutMs);
        if (d.getHeadersJson() != null && !d.getHeadersJson().trim().isEmpty()) {
            try {
                JsonUtil.parseObject(d.getHeadersJson());
            } catch (Exception e) {
                throw new IllegalArgumentException("headersJson 不是合法 JSON 对象: " + e.getMessage());
            }
        }
        if (d.getJudgeConfig() != null && !d.getJudgeConfig().trim().isEmpty()) {
            try {
                JsonUtil.parseObject(d.getJudgeConfig());
            } catch (Exception e) {
                throw new IllegalArgumentException("judgeConfig 不是合法 JSON 对象: " + e.getMessage());
            }
        }
        if (d.getEnabled() == null) {
            d.setEnabled(1);
        }
        d.setEnabled(d.getEnabled() == 0 ? 0 : 1);
    }

    private void normalizeCase(QaEvalCaseDO c) {
        if (c.getDatasetId() == null) {
            throw new IllegalArgumentException("datasetId 必填");
        }
        if (caseMapper != null && datasetMapper != null && datasetMapper.selectById(c.getDatasetId()) == null) {
            throw new IllegalArgumentException("评测集不存在: " + c.getDatasetId());
        }
        if (c.getInputText() == null || c.getInputText().trim().isEmpty()) {
            throw new IllegalArgumentException("inputText 必填");
        }
        if (c.getName() == null || c.getName().trim().isEmpty()) {
            String text = c.getInputText().trim();
            c.setName(text.length() <= 40 ? text : text.substring(0, 40));
        } else {
            c.setName(c.getName().trim());
        }
        if (c.getJudgeConfig() != null && !c.getJudgeConfig().trim().isEmpty()) {
            try {
                JsonUtil.parseObject(c.getJudgeConfig());
            } catch (Exception e) {
                throw new IllegalArgumentException("judgeConfig 不是合法 JSON 对象: " + e.getMessage());
            }
        }
        if (c.getEnabled() == null) {
            c.setEnabled(1);
        }
        c.setEnabled(c.getEnabled() == 0 ? 0 : 1);
    }

    private void assertCodeUnique(String code, Long excludeId) {
        QueryWrapper<QaEvalDatasetDO> q = new QueryWrapper<QaEvalDatasetDO>().eq("code", code);
        if (excludeId != null) {
            q.ne("id", excludeId);
        }
        Long count = datasetMapper.selectCount(q);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("code 已存在: " + code);
        }
    }

    private String nextRunCode(Date now) {
        String ts = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(now);
        int seq = Math.floorMod(runSeq.incrementAndGet(), 10000);
        return String.format("EVAL-%s-%04d", ts, seq);
    }

    private static String truncate(String s, int max) {
        if (s == null || s.length() <= max) {
            return s;
        }
        return s.substring(0, max) + "...";
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
