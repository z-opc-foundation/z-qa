package com.zifang.z.qa.web.api;

import com.zifang.z.meta.api.annotation.BizApi;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizParam;
import com.zifang.z.qa.admin.domain.entity.QaChaosExperimentDO;
import com.zifang.z.qa.admin.service.QaChaosService;
import com.zifang.z.qa.web.request.QaChaosExperimentReq;
import com.zifang.z.qa.web.response.QaChaosEventResp;
import com.zifang.z.qa.web.response.QaChaosExperimentResp;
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
 * 混沌工程 API：故障注入实验 CRUD/启停 + 注入事件查询。
 *
 * <p>启用的实验会在 QA 套件/计划执行 API 步骤时按 URL glob + 方法命中并注入故障。
 */
@RestController("qaChaosController")
@RequestMapping("/api/qa/chaos")
public class ChaosApi {

    @Autowired
    private QaChaosService chaosService;

    @GetMapping("/list")
    @BizApi(summary = "list", description = "查询混沌实验列表", tags = { "z-qa" })
    public QaResult<List<QaChaosExperimentResp>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.QUERY) String keyword) {
        return QaResult.ok(QaConverter.toList(chaosService.list(keyword), QaChaosExperimentResp.class));
    }

    @GetMapping("/get")
    @BizApi(summary = "get", description = "查询混沌实验详情", tags = { "z-qa" })
    public QaResult<QaChaosExperimentResp> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        QaChaosExperimentDO e = chaosService.get(id);
        if (e == null) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok(QaConverter.to(e, QaChaosExperimentResp.class));
    }

    @PostMapping("/add")
    @BizApi(summary = "add", description = "新增混沌实验", tags = { "z-qa" })
    public QaResult<Long> add(
            @RequestBody @BizParam(name = "req", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.BODY) QaChaosExperimentReq req) {
        try {
            QaChaosExperimentDO e = new QaChaosExperimentDO();
            BeanUtils.copyProperties(req, e);
            return QaResult.ok(chaosService.create(e));
        } catch (IllegalArgumentException ex) {
            return QaResult.badRequest(ex.getMessage());
        }
    }

    @PostMapping("/update")
    @BizApi(summary = "update", description = "更新混沌实验", tags = { "z-qa" })
    public QaResult<Void> update(
            @RequestBody @BizParam(name = "req", type = BizField.FieldType.STRING, description = "", position = BizParam.Position.BODY) QaChaosExperimentReq req) {
        try {
            QaChaosExperimentDO e = new QaChaosExperimentDO();
            BeanUtils.copyProperties(req, e);
            chaosService.update(e);
            return QaResult.ok();
        } catch (IllegalArgumentException ex) {
            return QaResult.badRequest(ex.getMessage());
        }
    }

    @PostMapping("/remove")
    @BizApi(summary = "remove", description = "删除混沌实验", tags = { "z-qa" })
    public QaResult<Void> remove(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id) {
        chaosService.delete(id);
        return QaResult.ok();
    }

    @PostMapping("/toggle")
    @BizApi(summary = "toggle", description = "启用/停用混沌实验", tags = { "z-qa" })
    public QaResult<Void> toggle(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long id,
            @RequestParam @BizParam(name = "enabled", type = BizField.FieldType.BOOLEAN, description = "", position = BizParam.Position.QUERY) Boolean enabled) {
        if (!chaosService.toggle(id, Boolean.TRUE.equals(enabled))) {
            return QaResult.notFound("not found");
        }
        return QaResult.ok();
    }

    @GetMapping("/events")
    @BizApi(summary = "events", description = "查询混沌注入事件记录", tags = { "z-qa" })
    public QaResult<List<QaChaosEventResp>> events(
            @RequestParam(required = false) @BizParam(name = "experimentId", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Long experimentId,
            @RequestParam(required = false) @BizParam(name = "limit", type = BizField.FieldType.INTEGER, description = "", position = BizParam.Position.QUERY) Integer limit) {
        return QaResult.ok(QaConverter.toList(chaosService.listEvents(experimentId, limit), QaChaosEventResp.class));
    }
}
