package com.zifang.z.qa.admin.service;

import com.zifang.z.qa.admin.domain.entity.QaChaosEventDO;
import com.zifang.z.qa.admin.domain.entity.QaChaosExperimentDO;

import java.util.List;

/** 混沌实验与注入事件服务。 */
public interface QaChaosService {

    List<QaChaosExperimentDO> list(String keyword);

    QaChaosExperimentDO get(Long id);

    Long create(QaChaosExperimentDO experiment);

    void update(QaChaosExperimentDO experiment);

    boolean delete(Long id);

    boolean toggle(Long id, boolean enabled);

    List<QaChaosEventDO> listEvents(Long experimentId, Integer limit);
}
