package com.zifang.z.qa.admin.service;

import com.zifang.z.qa.admin.domain.entity.QaEvalCaseDO;
import com.zifang.z.qa.admin.domain.entity.QaEvalDatasetDO;
import com.zifang.z.qa.admin.domain.entity.QaEvalResultDO;
import com.zifang.z.qa.admin.domain.entity.QaEvalRunDO;

import java.util.List;

/** LLM 评测回归服务（011 ⑦）：评测集/用例 CRUD + 触发回归 + 运行记录与逐用例结果查询。 */
public interface QaEvalService {

    List<QaEvalDatasetDO> listDatasets(String keyword);

    QaEvalDatasetDO getDataset(Long id);

    Long createDataset(QaEvalDatasetDO dataset);

    void updateDataset(QaEvalDatasetDO dataset);

    boolean deleteDataset(Long id);

    boolean toggleDataset(Long id, boolean enabled);

    List<QaEvalCaseDO> listCases(Long datasetId, String keyword);

    QaEvalCaseDO getCase(Long id);

    Long createCase(QaEvalCaseDO evalCase);

    void updateCase(QaEvalCaseDO evalCase);

    boolean deleteCase(Long id);

    /** 触发一次评测回归：先落 running 记录并绑定基线，再异步逐用例调用模型并判定。 */
    QaEvalRunDO trigger(Long datasetId, String triggeredBy);

    boolean abortRun(Long runId);

    List<QaEvalRunDO> listRuns(Long datasetId, Integer limit);

    QaEvalRunDO getRun(Long runId);

    List<QaEvalResultDO> listResults(Long runId, Integer limit);
}
