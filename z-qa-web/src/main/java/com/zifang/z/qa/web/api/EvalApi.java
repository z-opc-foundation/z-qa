package com.zifang.z.qa.web.api;

import com.zifang.z.meta.api.annotation.BizApi;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizParam;
import com.zifang.z.qa.admin.domain.entity.QaEvalCaseDO;
import com.zifang.z.qa.admin.domain.entity.QaEvalDatasetDO;
import com.zifang.z.qa.admin.domain.entity.QaEvalRunDO;
import com.zifang.z.qa.admin.service.QaEvalService;
import com.zifang.z.qa.web.request.QaEvalCaseReq;
import com.zifang.z.qa.web.request.QaEvalDatasetReq;
import com.zifang.z.qa.web.response.QaEvalCaseResp;
import com.zifang.z.qa.web.response.QaEvalDatasetResp;
import com.zifang.z.qa.web.response.QaEvalResultResp;
import com.zifang.z.qa.web.response.QaEvalRunResp;
import com.zifang.z.qa.web.response.QaResult;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * LLM 评测回归 API（011 ⑦）：评测集/用例 CRUD + 触发回归 + 运行记录与逐用例结果查询。
 *
 * <p>prompt / 模型改动后触发一次回归，通过率低于阈值或相对基线跌幅超过 {@code maxRegressionDrop}
 * 即判 failed，并在 {@code regressedCases} 列出回归用例。</p>
 */
@RestController("qaEvalController")
@RequestMapping("/api/qa/eval")
public class EvalApi {

    @Autowired
    private QaEvalService evalService;

    @GetMapping("/datasets")
    @BizApi(summary = "datasets", description = "查询评测集列表", tags = { "z-qa" })
    public QaResult<List<QaEvalDatasetResp>> listDatasets(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.QUERY) String keyword) {
        return QaResult.ok(QaConverter.toList(evalService.listDatasets(keyword), QaEvalDatasetResp.class));
    }

    @GetMapping("/dataset/get")
    @BizApi(summary = "dataset/get", description = "查询评测集详情", tags = { "z-qa" })
    public QaResult<QaEvalDatasetResp> getDataset(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        QaEvalDatasetDO d = evalService.getDataset(id);
        if (d == null) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok(QaConverter.to(d, QaEvalDatasetResp.class));
    }

    @PostMapping("/dataset/add")
    @BizApi(summary = "dataset/add", description = "新增评测集", tags = { "z-qa" })
    public QaResult<Long> addDataset(
            @RequestBody @BizParam(name = "req", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.BODY) QaEvalDatasetReq req) {
        try {
            QaEvalDatasetDO d = new QaEvalDatasetDO();
            BeanUtils.copyProperties(req, d);
            return QaResult.ok(evalService.createDataset(d));
        } catch (IllegalArgumentException e) {
            return QaResult.badRequest(e.getMessage());
        }
    }

    @PostMapping("/dataset/update")
    @BizApi(summary = "dataset/update", description = "更新评测集", tags = { "z-qa" })
    public QaResult<Void> updateDataset(
            @RequestBody @BizParam(name = "req", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.BODY) QaEvalDatasetReq req) {
        try {
            QaEvalDatasetDO d = new QaEvalDatasetDO();
            BeanUtils.copyProperties(req, d);
            evalService.updateDataset(d);
            return QaResult.ok();
        } catch (IllegalArgumentException e) {
            return QaResult.badRequest(e.getMessage());
        }
    }

    @PostMapping("/dataset/remove")
    @BizApi(summary = "dataset/remove", description = "删除评测集", tags = { "z-qa" })
    public QaResult<Void> removeDataset(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        evalService.deleteDataset(id);
        return QaResult.ok();
    }

    @PostMapping("/dataset/toggle")
    @BizApi(summary = "dataset/toggle", description = "启用/停用评测集", tags = { "z-qa" })
    public QaResult<Void> toggleDataset(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id,
            @RequestParam @BizParam(name = "enabled", type = BizField.FieldType.BOOLEAN, description = "", position = BizParam.Position.QUERY) Boolean enabled) {
        if (!evalService.toggleDataset(id, Boolean.TRUE.equals(enabled))) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok();
    }

    @GetMapping("/cases")
    @BizApi(summary = "cases", description = "查询评测用例列表", tags = { "z-qa" })
    public QaResult<List<QaEvalCaseResp>> listCases(
            @RequestParam(required = false) @BizParam(name = "datasetId", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long datasetId,
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.QUERY) String keyword) {
        return QaResult.ok(QaConverter.toList(evalService.listCases(datasetId, keyword), QaEvalCaseResp.class));
    }

    @GetMapping("/case/get")
    @BizApi(summary = "case/get", description = "查询评测用例详情", tags = { "z-qa" })
    public QaResult<QaEvalCaseResp> getCase(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        QaEvalCaseDO c = evalService.getCase(id);
        if (c == null) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok(QaConverter.to(c, QaEvalCaseResp.class));
    }

    @PostMapping("/case/add")
    @BizApi(summary = "case/add", description = "新增评测用例", tags = { "z-qa" })
    public QaResult<Long> addCase(
            @RequestBody @BizParam(name = "req", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.BODY) QaEvalCaseReq req) {
        try {
            QaEvalCaseDO c = new QaEvalCaseDO();
            BeanUtils.copyProperties(req, c);
            return QaResult.ok(evalService.createCase(c));
        } catch (IllegalArgumentException e) {
            return QaResult.badRequest(e.getMessage());
        }
    }

    @PostMapping("/case/update")
    @BizApi(summary = "case/update", description = "更新评测用例", tags = { "z-qa" })
    public QaResult<Void> updateCase(
            @RequestBody @BizParam(name = "req", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.BODY) QaEvalCaseReq req) {
        try {
            QaEvalCaseDO c = new QaEvalCaseDO();
            BeanUtils.copyProperties(req, c);
            evalService.updateCase(c);
            return QaResult.ok();
        } catch (IllegalArgumentException e) {
            return QaResult.badRequest(e.getMessage());
        }
    }

    @PostMapping("/case/remove")
    @BizApi(summary = "case/remove", description = "删除评测用例", tags = { "z-qa" })
    public QaResult<Void> removeCase(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        evalService.deleteCase(id);
        return QaResult.ok();
    }

    @PostMapping("/run")
    @BizApi(summary = "run", description = "触发一次评测回归", tags = { "z-qa" })
    public QaResult<QaEvalRunResp> run(
            @RequestParam @BizParam(name = "datasetId", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long datasetId,
            @RequestParam(required = false) @BizParam(name = "triggeredBy", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.QUERY) String triggeredBy) {
        try {
            QaEvalRunDO run = evalService.trigger(datasetId, triggeredBy);
            return QaResult.ok(QaConverter.to(run, QaEvalRunResp.class));
        } catch (IllegalArgumentException e) {
            return QaResult.badRequest(e.getMessage());
        }
    }

    @PostMapping("/run/abort")
    @BizApi(summary = "run/abort", description = "中止运行中的评测回归", tags = { "z-qa" })
    public QaResult<Boolean> abort(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "评测运行记录 ID", position = BizParam.Position.QUERY) Long id) {
        return QaResult.ok(evalService.abortRun(id));
    }

    @GetMapping("/runs")
    @BizApi(summary = "runs", description = "查询评测运行记录列表", tags = { "z-qa" })
    public QaResult<List<QaEvalRunResp>> runs(
            @RequestParam(required = false) @BizParam(name = "datasetId", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long datasetId,
            @RequestParam(required = false) @BizParam(name = "limit", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Integer limit) {
        return QaResult.ok(QaConverter.toList(evalService.listRuns(datasetId, limit), QaEvalRunResp.class));
    }

    @GetMapping("/run/get")
    @BizApi(summary = "run/get", description = "查询单条评测运行记录", tags = { "z-qa" })
    public QaResult<QaEvalRunResp> getRun(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        QaEvalRunDO run = evalService.getRun(id);
        if (run == null) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok(QaConverter.to(run, QaEvalRunResp.class));
    }

    @GetMapping("/results")
    @BizApi(summary = "results", description = "查询某次评测运行的逐用例结果", tags = { "z-qa" })
    public QaResult<List<QaEvalResultResp>> results(
            @RequestParam @BizParam(name = "runId", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long runId,
            @RequestParam(required = false) @BizParam(name = "limit", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Integer limit) {
        return QaResult.ok(QaConverter.toList(evalService.listResults(runId, limit), QaEvalResultResp.class));
    }
}
