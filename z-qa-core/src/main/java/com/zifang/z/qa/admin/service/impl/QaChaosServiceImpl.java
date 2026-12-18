package com.zifang.z.qa.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.z.meta.api.annotation.BizMethod;
import com.zifang.z.qa.admin.domain.entity.QaChaosEventDO;
import com.zifang.z.qa.admin.domain.entity.QaChaosExperimentDO;
import com.zifang.z.qa.admin.domain.mapper.QaChaosEventMapper;
import com.zifang.z.qa.admin.domain.mapper.QaChaosExperimentMapper;
import com.zifang.z.qa.admin.engine.QaChaosSupport;
import com.zifang.z.qa.admin.service.QaChaosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/** 混沌实验服务实现：实验 CRUD/启停 + 注入事件查询。 */
@Service
public class QaChaosServiceImpl implements QaChaosService {

    @Autowired
    private QaChaosExperimentMapper experimentMapper;
    @Autowired
    private QaChaosEventMapper eventMapper;

    @Override
    @BizMethod(name = "listChaosExperiments", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public List<QaChaosExperimentDO> list(String keyword) {
        QueryWrapper<QaChaosExperimentDO> q = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            q.and(w -> w.like("name", kw).or().like("code", kw).or().like("target_pattern", kw));
        }
        q.orderByDesc("gmt_create").orderByDesc("id");
        return experimentMapper.selectList(q);
    }

    @Override
    @BizMethod(name = "getChaosExperiment", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public QaChaosExperimentDO get(Long id) {
        return id == null ? null : experimentMapper.selectById(id);
    }

    @Override
    @BizMethod(name = "createChaosExperiment", module = "z-qa", description = "", operation = BizMethod.Operation.CREATE)
    public Long create(QaChaosExperimentDO experiment) {
        if (experiment == null) {
            throw new IllegalArgumentException("请求体为空");
        }
        normalize(experiment);
        assertCodeUnique(experiment.getCode(), null);
        Date now = new Date();
        experiment.setId(null);
        experiment.setGmtCreate(now);
        experiment.setGmtModified(now);
        experimentMapper.insert(experiment);
        return experiment.getId();
    }

    @Override
    @BizMethod(name = "updateChaosExperiment", module = "z-qa", description = "", operation = BizMethod.Operation.UPDATE)
    public void update(QaChaosExperimentDO experiment) {
        if (experiment == null || experiment.getId() == null) {
            throw new IllegalArgumentException("id 必传");
        }
        QaChaosExperimentDO old = experimentMapper.selectById(experiment.getId());
        if (old == null) {
            throw new IllegalArgumentException("混沌实验不存在: " + experiment.getId());
        }
        normalize(experiment);
        assertCodeUnique(experiment.getCode(), experiment.getId());
        experiment.setGmtCreate(old.getGmtCreate());
        experiment.setGmtModified(new Date());
        experimentMapper.updateById(experiment);
    }

    @Override
    @BizMethod(name = "deleteChaosExperiment", module = "z-qa", description = "", operation = BizMethod.Operation.DELETE)
    public boolean delete(Long id) {
        return id != null && experimentMapper.deleteById(id) > 0;
    }

    @Override
    @BizMethod(name = "toggleChaosExperiment", module = "z-qa", description = "", operation = BizMethod.Operation.ACTION)
    public boolean toggle(Long id, boolean enabled) {
        QaChaosExperimentDO e = id == null ? null : experimentMapper.selectById(id);
        if (e == null) {
            return false;
        }
        e.setEnabled(enabled ? 1 : 0);
        e.setGmtModified(new Date());
        experimentMapper.updateById(e);
        return true;
    }

    @Override
    @BizMethod(name = "listChaosEvents", module = "z-qa", description = "", operation = BizMethod.Operation.QUERY)
    public List<QaChaosEventDO> listEvents(Long experimentId, Integer limit) {
        int lim = limit == null ? 50 : Math.max(1, Math.min(200, limit));
        QueryWrapper<QaChaosEventDO> q = new QueryWrapper<>();
        if (experimentId != null) {
            q.eq("experiment_id", experimentId);
        }
        q.orderByDesc("id").last("LIMIT " + lim);
        return eventMapper.selectList(q);
    }

    private void normalize(QaChaosExperimentDO e) {
        if (e.getCode() == null || e.getCode().trim().isEmpty()) {
            throw new IllegalArgumentException("code 必填");
        }
        if (e.getName() == null || e.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("name 必填");
        }
        e.setCode(e.getCode().trim());
        e.setName(e.getName().trim());
        e.setTargetPattern(QaChaosSupport.normalizeTargetPattern(e.getTargetPattern()));
        e.setMethod(QaChaosSupport.normalizeTargetMethod(e.getMethod()));
        String faultType = QaChaosSupport.normalizeFaultType(e.getFaultType());
        e.setFaultType(faultType);
        e.setFaultParams(QaChaosSupport.normalizeFaultParams(faultType, e.getFaultParams()));
        e.setRatePercent(QaChaosSupport.normalizeRate(e.getRatePercent()));
        if (e.getEnabled() == null) {
            e.setEnabled(0);
        }
        e.setEnabled(e.getEnabled() == 1 ? 1 : 0);
    }

    private void assertCodeUnique(String code, Long excludeId) {
        QueryWrapper<QaChaosExperimentDO> q = new QueryWrapper<QaChaosExperimentDO>().eq("code", code);
        if (excludeId != null) {
            q.ne("id", excludeId);
        }
        Long count = experimentMapper.selectCount(q);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("code 已存在: " + code);
        }
    }
}
