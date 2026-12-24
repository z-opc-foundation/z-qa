package com.zifang.z.qa.web.response;

import java.io.Serializable;
import java.util.Date;

/** LLM 评测运行记录出参 */
public class QaEvalRunResp implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long datasetId;

    private String runCode;

    private String status;

    private String model;

    private String promptSnapshot;

    private Long baselineRunId;

    private Double baselinePassRate;

    private Integer totalCases;

    private Integer passedCases;

    private Integer failedCases;

    private Integer errorCases;

    private Double passRate;

    private Double passThreshold;

    private Double passRateDelta;

    private Integer regression;

    private String regressedCases;

    private Double avgLatencyMs;

    private Long totalTokens;

    private Long elapsedMs;

    private String triggeredBy;

    private Date startedAt;

    private Date finishedAt;

    private String tenantCode;

    private Date gmtCreate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDatasetId() {
        return datasetId;
    }

    public void setDatasetId(Long datasetId) {
        this.datasetId = datasetId;
    }

    public String getRunCode() {
        return runCode;
    }

    public void setRunCode(String runCode) {
        this.runCode = runCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getPromptSnapshot() {
        return promptSnapshot;
    }

    public void setPromptSnapshot(String promptSnapshot) {
        this.promptSnapshot = promptSnapshot;
    }

    public Long getBaselineRunId() {
        return baselineRunId;
    }

    public void setBaselineRunId(Long baselineRunId) {
        this.baselineRunId = baselineRunId;
    }

    public Double getBaselinePassRate() {
        return baselinePassRate;
    }

    public void setBaselinePassRate(Double baselinePassRate) {
        this.baselinePassRate = baselinePassRate;
    }

    public Integer getTotalCases() {
        return totalCases;
    }

    public void setTotalCases(Integer totalCases) {
        this.totalCases = totalCases;
    }

    public Integer getPassedCases() {
        return passedCases;
    }

    public void setPassedCases(Integer passedCases) {
        this.passedCases = passedCases;
    }

    public Integer getFailedCases() {
        return failedCases;
    }

    public void setFailedCases(Integer failedCases) {
        this.failedCases = failedCases;
    }

    public Integer getErrorCases() {
        return errorCases;
    }

    public void setErrorCases(Integer errorCases) {
        this.errorCases = errorCases;
    }

    public Double getPassRate() {
        return passRate;
    }

    public void setPassRate(Double passRate) {
        this.passRate = passRate;
    }

    public Double getPassThreshold() {
        return passThreshold;
    }

    public void setPassThreshold(Double passThreshold) {
        this.passThreshold = passThreshold;
    }

    public Double getPassRateDelta() {
        return passRateDelta;
    }

    public void setPassRateDelta(Double passRateDelta) {
        this.passRateDelta = passRateDelta;
    }

    public Integer getRegression() {
        return regression;
    }

    public void setRegression(Integer regression) {
        this.regression = regression;
    }

    public String getRegressedCases() {
        return regressedCases;
    }

    public void setRegressedCases(String regressedCases) {
        this.regressedCases = regressedCases;
    }

    public Double getAvgLatencyMs() {
        return avgLatencyMs;
    }

    public void setAvgLatencyMs(Double avgLatencyMs) {
        this.avgLatencyMs = avgLatencyMs;
    }

    public Long getTotalTokens() {
        return totalTokens;
    }

    public void setTotalTokens(Long totalTokens) {
        this.totalTokens = totalTokens;
    }

    public Long getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(Long elapsedMs) {
        this.elapsedMs = elapsedMs;
    }

    public String getTriggeredBy() {
        return triggeredBy;
    }

    public void setTriggeredBy(String triggeredBy) {
        this.triggeredBy = triggeredBy;
    }

    public Date getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Date startedAt) {
        this.startedAt = startedAt;
    }

    public Date getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Date finishedAt) {
        this.finishedAt = finishedAt;
    }

    public String getTenantCode() {
        return tenantCode;
    }

    public void setTenantCode(String tenantCode) {
        this.tenantCode = tenantCode;
    }

    public Date getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(Date gmtCreate) {
        this.gmtCreate = gmtCreate;
    }
}
