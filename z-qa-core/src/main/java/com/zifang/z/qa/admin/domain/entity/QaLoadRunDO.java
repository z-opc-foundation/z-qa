package com.zifang.z.qa.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.util.Date;

@BizModel(name = "z_qa_load_run", module = "z-qa", description = "z_qa_load_run")
@TableName("z_qa_load_run")
public class QaLoadRunDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "id", type = BizField.FieldType.INTEGER)
    private Long id;

    @TableField("load_test_id")
    @BizField(name = "loadTestId", type = BizField.FieldType.INTEGER)
    private Long loadTestId;

    @TableField("run_code")
    @BizField(name = "runCode", type = BizField.FieldType.STRING)
    private String runCode;

    @TableField("status")
    @BizField(name = "status", type = BizField.FieldType.STRING)
    private String status;

    @TableField("target_url")
    @BizField(name = "targetUrl", type = BizField.FieldType.STRING)
    private String targetUrl;

    @TableField("method")
    @BizField(name = "method", type = BizField.FieldType.STRING)
    private String method;

    @TableField("concurrency")
    @BizField(name = "concurrency", type = BizField.FieldType.INTEGER)
    private Integer concurrency;

    @TableField("duration_sec")
    @BizField(name = "durationSec", type = BizField.FieldType.INTEGER)
    private Integer durationSec;

    @TableField("elapsed_ms")
    @BizField(name = "elapsedMs", type = BizField.FieldType.INTEGER)
    private Long elapsedMs;

    @TableField("started_at")
    @BizField(name = "startedAt", type = BizField.FieldType.DATETIME)
    private Date startedAt;

    @TableField("finished_at")
    @BizField(name = "finishedAt", type = BizField.FieldType.DATETIME)
    private Date finishedAt;

    @TableField("total_requests")
    @BizField(name = "totalRequests", type = BizField.FieldType.INTEGER)
    private Long totalRequests;

    @TableField("success_requests")
    @BizField(name = "successRequests", type = BizField.FieldType.INTEGER)
    private Long successRequests;

    @TableField("failed_requests")
    @BizField(name = "failedRequests", type = BizField.FieldType.INTEGER)
    private Long failedRequests;

    @TableField("error_rate")
    @BizField(name = "errorRate", type = BizField.FieldType.DECIMAL)
    private Double errorRate;

    @TableField("avg_ms")
    @BizField(name = "avgMs", type = BizField.FieldType.DECIMAL)
    private Double avgMs;

    @TableField("min_ms")
    @BizField(name = "minMs", type = BizField.FieldType.INTEGER)
    private Long minMs;

    @TableField("max_ms")
    @BizField(name = "maxMs", type = BizField.FieldType.INTEGER)
    private Long maxMs;

    @TableField("p50_ms")
    @BizField(name = "p50Ms", type = BizField.FieldType.INTEGER)
    private Long p50Ms;

    @TableField("p95_ms")
    @BizField(name = "p95Ms", type = BizField.FieldType.INTEGER)
    private Long p95Ms;

    @TableField("p99_ms")
    @BizField(name = "p99Ms", type = BizField.FieldType.INTEGER)
    private Long p99Ms;

    @TableField("qps")
    @BizField(name = "qps", type = BizField.FieldType.DECIMAL)
    private Double qps;

    @TableField("baseline_run_id")
    @BizField(name = "baselineRunId", type = BizField.FieldType.INTEGER)
    private Long baselineRunId;

    @TableField("baseline_p95_ms")
    @BizField(name = "baselineP95Ms", type = BizField.FieldType.INTEGER)
    private Long baselineP95Ms;

    @TableField("baseline_qps")
    @BizField(name = "baselineQps", type = BizField.FieldType.DECIMAL)
    private Double baselineQps;

    @TableField("p95_delta_percent")
    @BizField(name = "p95DeltaPercent", type = BizField.FieldType.DECIMAL)
    private Double p95DeltaPercent;

    @TableField("qps_delta_percent")
    @BizField(name = "qpsDeltaPercent", type = BizField.FieldType.DECIMAL)
    private Double qpsDeltaPercent;

    @TableField("regression")
    @BizField(name = "regression", type = BizField.FieldType.INTEGER)
    private Integer regression;

    @TableField("status_counts")
    @BizField(name = "statusCounts", type = BizField.FieldType.JSON)
    private String statusCounts;

    @TableField("error_samples")
    @BizField(name = "errorSamples", type = BizField.FieldType.JSON)
    private String errorSamples;

    @TableField("triggered_by")
    @BizField(name = "triggeredBy", type = BizField.FieldType.STRING)
    private String triggeredBy;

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

    public Long getLoadTestId() {
        return loadTestId;
    }

    public void setLoadTestId(Long loadTestId) {
        this.loadTestId = loadTestId;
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

    public String getTargetUrl() {
        return targetUrl;
    }

    public void setTargetUrl(String targetUrl) {
        this.targetUrl = targetUrl;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Integer getConcurrency() {
        return concurrency;
    }

    public void setConcurrency(Integer concurrency) {
        this.concurrency = concurrency;
    }

    public Integer getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(Integer durationSec) {
        this.durationSec = durationSec;
    }

    public Long getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(Long elapsedMs) {
        this.elapsedMs = elapsedMs;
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

    public Long getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(Long totalRequests) {
        this.totalRequests = totalRequests;
    }

    public Long getSuccessRequests() {
        return successRequests;
    }

    public void setSuccessRequests(Long successRequests) {
        this.successRequests = successRequests;
    }

    public Long getFailedRequests() {
        return failedRequests;
    }

    public void setFailedRequests(Long failedRequests) {
        this.failedRequests = failedRequests;
    }

    public Double getErrorRate() {
        return errorRate;
    }

    public void setErrorRate(Double errorRate) {
        this.errorRate = errorRate;
    }

    public Double getAvgMs() {
        return avgMs;
    }

    public void setAvgMs(Double avgMs) {
        this.avgMs = avgMs;
    }

    public Long getMinMs() {
        return minMs;
    }

    public void setMinMs(Long minMs) {
        this.minMs = minMs;
    }

    public Long getMaxMs() {
        return maxMs;
    }

    public void setMaxMs(Long maxMs) {
        this.maxMs = maxMs;
    }

    public Long getP50Ms() {
        return p50Ms;
    }

    public void setP50Ms(Long p50Ms) {
        this.p50Ms = p50Ms;
    }

    public Long getP95Ms() {
        return p95Ms;
    }

    public void setP95Ms(Long p95Ms) {
        this.p95Ms = p95Ms;
    }

    public Long getP99Ms() {
        return p99Ms;
    }

    public void setP99Ms(Long p99Ms) {
        this.p99Ms = p99Ms;
    }

    public Double getQps() {
        return qps;
    }

    public void setQps(Double qps) {
        this.qps = qps;
    }

    public Long getBaselineRunId() {
        return baselineRunId;
    }

    public void setBaselineRunId(Long baselineRunId) {
        this.baselineRunId = baselineRunId;
    }

    public Long getBaselineP95Ms() {
        return baselineP95Ms;
    }

    public void setBaselineP95Ms(Long baselineP95Ms) {
        this.baselineP95Ms = baselineP95Ms;
    }

    public Double getBaselineQps() {
        return baselineQps;
    }

    public void setBaselineQps(Double baselineQps) {
        this.baselineQps = baselineQps;
    }

    public Double getP95DeltaPercent() {
        return p95DeltaPercent;
    }

    public void setP95DeltaPercent(Double p95DeltaPercent) {
        this.p95DeltaPercent = p95DeltaPercent;
    }

    public Double getQpsDeltaPercent() {
        return qpsDeltaPercent;
    }

    public void setQpsDeltaPercent(Double qpsDeltaPercent) {
        this.qpsDeltaPercent = qpsDeltaPercent;
    }

    public Integer getRegression() {
        return regression;
    }

    public void setRegression(Integer regression) {
        this.regression = regression;
    }

    public String getStatusCounts() {
        return statusCounts;
    }

    public void setStatusCounts(String statusCounts) {
        this.statusCounts = statusCounts;
    }

    public String getErrorSamples() {
        return errorSamples;
    }

    public void setErrorSamples(String errorSamples) {
        this.errorSamples = errorSamples;
    }

    public String getTriggeredBy() {
        return triggeredBy;
    }

    public void setTriggeredBy(String triggeredBy) {
        this.triggeredBy = triggeredBy;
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
