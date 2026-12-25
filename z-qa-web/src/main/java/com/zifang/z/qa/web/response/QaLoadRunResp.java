package com.zifang.z.qa.web.response;

import java.io.Serializable;
import java.util.Date;

/** 压测运行记录出参 */
public class QaLoadRunResp implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long loadTestId;

    private String runCode;

    private String status;

    private String targetUrl;

    private String method;

    private Integer concurrency;

    private Integer durationSec;

    private Long elapsedMs;

    private Date startedAt;

    private Date finishedAt;

    private Long totalRequests;

    private Long successRequests;

    private Long failedRequests;

    private Double errorRate;

    private Double avgMs;

    private Long minMs;

    private Long maxMs;

    private Long p50Ms;

    private Long p95Ms;

    private Long p99Ms;

    private Double qps;

    private Long baselineRunId;

    private Long baselineP95Ms;

    private Double baselineQps;

    private Double p95DeltaPercent;

    private Double qpsDeltaPercent;

    private Integer regression;

    private String statusCounts;

    private String errorSamples;

    private String triggeredBy;

    private String tenantCode;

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
