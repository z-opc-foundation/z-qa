package com.zifang.z.qa.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.util.Date;

@BizModel(name = "z_qa_eval_run", module = "z-qa", description = "z_qa_eval_run")
@TableName("z_qa_eval_run")
public class QaEvalRunDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "id", type = BizField.FieldType.INTEGER)
    private Long id;

    @TableField("dataset_id")
    @BizField(name = "datasetId", type = BizField.FieldType.INTEGER)
    private Long datasetId;

    @TableField("run_code")
    @BizField(name = "runCode", type = BizField.FieldType.STRING)
    private String runCode;

    @TableField("status")
    @BizField(name = "status", type = BizField.FieldType.STRING)
    private String status;

    @TableField("model")
    @BizField(name = "model", type = BizField.FieldType.STRING)
    private String model;

    @TableField("prompt_snapshot")
    @BizField(name = "promptSnapshot", type = BizField.FieldType.TEXT)
    private String promptSnapshot;

    @TableField("baseline_run_id")
    @BizField(name = "baselineRunId", type = BizField.FieldType.INTEGER)
    private Long baselineRunId;

    @TableField("baseline_pass_rate")
    @BizField(name = "baselinePassRate", type = BizField.FieldType.DECIMAL)
    private Double baselinePassRate;

    @TableField("total_cases")
    @BizField(name = "totalCases", type = BizField.FieldType.INTEGER)
    private Integer totalCases;

    @TableField("passed_cases")
    @BizField(name = "passedCases", type = BizField.FieldType.INTEGER)
    private Integer passedCases;

    @TableField("failed_cases")
    @BizField(name = "failedCases", type = BizField.FieldType.INTEGER)
    private Integer failedCases;

    @TableField("error_cases")
    @BizField(name = "errorCases", type = BizField.FieldType.INTEGER)
    private Integer errorCases;

    @TableField("pass_rate")
    @BizField(name = "passRate", type = BizField.FieldType.DECIMAL)
    private Double passRate;

    @TableField("pass_threshold")
    @BizField(name = "passThreshold", type = BizField.FieldType.DECIMAL)
    private Double passThreshold;

    @TableField("pass_rate_delta")
    @BizField(name = "passRateDelta", type = BizField.FieldType.DECIMAL)
    private Double passRateDelta;

    @TableField("regression")
    @BizField(name = "regression", type = BizField.FieldType.INTEGER)
    private Integer regression;

    @TableField("regressed_cases")
    @BizField(name = "regressedCases", type = BizField.FieldType.JSON)
    private String regressedCases;

    @TableField("avg_latency_ms")
    @BizField(name = "avgLatencyMs", type = BizField.FieldType.DECIMAL)
    private Double avgLatencyMs;

    @TableField("total_tokens")
    @BizField(name = "totalTokens", type = BizField.FieldType.INTEGER)
    private Long totalTokens;

    @TableField("elapsed_ms")
    @BizField(name = "elapsedMs", type = BizField.FieldType.INTEGER)
    private Long elapsedMs;

    @TableField("triggered_by")
    @BizField(name = "triggeredBy", type = BizField.FieldType.STRING)
    private String triggeredBy;

    @TableField("started_at")
    @BizField(name = "startedAt", type = BizField.FieldType.DATETIME)
    private Date startedAt;

    @TableField("finished_at")
    @BizField(name = "finishedAt", type = BizField.FieldType.DATETIME)
    private Date finishedAt;

    @TableField("tenant_code")
    @BizField(name = "tenantCode", type = BizField.FieldType.STRING)
    private String tenantCode;

    @TableField("gmt_create")
    @BizField(name = "gmtCreate", type = BizField.FieldType.DATETIME)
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
