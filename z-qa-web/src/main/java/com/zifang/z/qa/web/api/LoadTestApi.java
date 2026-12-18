package com.zifang.z.qa.web.api;

import com.zifang.z.meta.api.annotation.BizApi;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizParam;
import com.zifang.z.qa.admin.domain.entity.QaLoadRunDO;
import com.zifang.z.qa.admin.domain.entity.QaLoadTestDO;
import com.zifang.z.qa.admin.service.QaLoadTestService;
import com.zifang.z.qa.web.request.QaLoadTestReq;
import com.zifang.z.qa.web.response.QaLoadRunResp;
import com.zifang.z.qa.web.response.QaLoadTestResp;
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
 * 压测 API：场景 CRUD/启停 + 触发运行 + 运行记录/指标查询与中止。
 */
@RestController("qaLoadTestController")
@RequestMapping("/api/qa/load")
public class LoadTestApi {

    @Autowired
    private QaLoadTestService loadTestService;

    @GetMapping("/list")
    @BizApi(summary = "list", description = "查询压测场景列表", tags = { "z-qa" })
    public QaResult<List<QaLoadTestResp>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.QUERY) String keyword) {
        return QaResult.ok(QaConverter.toList(loadTestService.list(keyword), QaLoadTestResp.class));
    }

    @GetMapping("/get")
    @BizApi(summary = "get", description = "查询压测场景详情", tags = { "z-qa" })
    public QaResult<QaLoadTestResp> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        QaLoadTestDO t = loadTestService.get(id);
        if (t == null) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok(QaConverter.to(t, QaLoadTestResp.class));
    }

    @PostMapping("/add")
    @BizApi(summary = "add", description = "新增压测场景", tags = { "z-qa" })
    public QaResult<Long> add(
            @RequestBody @BizParam(name = "req", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.BODY) QaLoadTestReq req) {
        try {
            QaLoadTestDO t = new QaLoadTestDO();
            BeanUtils.copyProperties(req, t);
            return QaResult.ok(loadTestService.create(t));
        } catch (IllegalArgumentException e) {
            return QaResult.badRequest(e.getMessage());
        }
    }

    @PostMapping("/update")
    @BizApi(summary = "update", description = "更新压测场景", tags = { "z-qa" })
    public QaResult<Void> update(
            @RequestBody @BizParam(name = "req", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.BODY) QaLoadTestReq req) {
        try {
            QaLoadTestDO t = new QaLoadTestDO();
            BeanUtils.copyProperties(req, t);
            loadTestService.update(t);
            return QaResult.ok();
        } catch (IllegalArgumentException e) {
            return QaResult.badRequest(e.getMessage());
        }
    }

    @PostMapping("/remove")
    @BizApi(summary = "remove", description = "删除压测场景", tags = { "z-qa" })
    public QaResult<Void> remove(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        loadTestService.delete(id);
        return QaResult.ok();
    }

    @PostMapping("/toggle")
    @BizApi(summary = "toggle", description = "启用/停用压测场景", tags = { "z-qa" })
    public QaResult<Void> toggle(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id,
            @RequestParam @BizParam(name = "enabled", type = BizField.FieldType.BOOLEAN, description = "", position = BizParam.Position.QUERY) Boolean enabled) {
        if (!loadTestService.toggle(id, Boolean.TRUE.equals(enabled))) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok();
    }

    @PostMapping("/run")
    @BizApi(summary = "run", description = "触发一次压测运行", tags = { "z-qa" })
    public QaResult<QaLoadRunResp> run(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id,
            @RequestParam(required = false) @BizParam(name = "triggeredBy", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.QUERY) String triggeredBy) {
        try {
            QaLoadRunDO run = loadTestService.trigger(id, triggeredBy);
            return QaResult.ok(QaConverter.to(run, QaLoadRunResp.class));
        } catch (IllegalArgumentException e) {
            return QaResult.badRequest(e.getMessage());
        }
    }

    @PostMapping("/run/abort")
    @BizApi(summary = "run/abort", description = "中止运行中的压测", tags = { "z-qa" })
    public QaResult<Boolean> abort(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "压测运行记录 ID", position = BizParam.Position.QUERY) Long id) {
        return QaResult.ok(loadTestService.abortRun(id));
    }

    @GetMapping("/runs")
    @BizApi(summary = "runs", description = "查询压测运行记录列表", tags = { "z-qa" })
    public QaResult<List<QaLoadRunResp>> runs(
            @RequestParam(required = false) @BizParam(name = "loadTestId", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long loadTestId,
            @RequestParam(required = false) @BizParam(name = "limit", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Integer limit) {
        return QaResult.ok(QaConverter.toList(loadTestService.listRuns(loadTestId, limit), QaLoadRunResp.class));
    }

    @GetMapping("/run/get")
    @BizApi(summary = "run/get", description = "查询单条压测运行记录", tags = { "z-qa" })
    public QaResult<QaLoadRunResp> getRun(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        QaLoadRunDO run = loadTestService.getRun(id);
        if (run == null) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok(QaConverter.to(run, QaLoadRunResp.class));
    }
}
