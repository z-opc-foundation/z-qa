package com.zifang.z.qa.admin.service;

import com.zifang.z.qa.admin.domain.entity.QaLoadRunDO;
import com.zifang.z.qa.admin.domain.entity.QaLoadTestDO;

import java.util.List;

/** 压测场景与运行记录服务。 */
public interface QaLoadTestService {

    List<QaLoadTestDO> list(String keyword);

    QaLoadTestDO get(Long id);

    Long create(QaLoadTestDO loadTest);

    void update(QaLoadTestDO loadTest);

    boolean delete(Long id);

    boolean toggle(Long id, boolean enabled);

    /** 触发一次压测：先落 running 记录，再异步执行并回写指标。 */
    QaLoadRunDO trigger(Long id, String triggeredBy);

    /** 中止运行中的压测；已不在本实例运行中的 running 记录直接落为 cancelled。 */
    boolean abortRun(Long runId);

    List<QaLoadRunDO> listRuns(Long loadTestId, Integer limit);

    QaLoadRunDO getRun(Long runId);
}
