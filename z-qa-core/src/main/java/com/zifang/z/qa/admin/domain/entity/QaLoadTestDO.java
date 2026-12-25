package com.zifang.z.qa.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.util.Date;

@BizModel(name = "z_qa_load_test", module = "z-qa", description = "z_qa_load_test")
@TableName("z_qa_load_test")
public class QaLoadTestDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "id", type = BizField.FieldType.INTEGER)
    private Long id;

    @TableField("code")
    @BizField(name = "code", type = BizField.FieldType.STRING)
    private String code;

    @TableField("name")
    @BizField(name = "name", type = BizField.FieldType.STRING)
    private String name;

    @TableField("description")
    @BizField(name = "description", type = BizField.FieldType.STRING)
    private String description;

    @TableField("target_url")
    @BizField(name = "targetUrl", type = BizField.FieldType.STRING)
    private String targetUrl;

    @TableField("method")
    @BizField(name = "method", type = BizField.FieldType.STRING)
    private String method;

    @TableField("headers_json")
    @BizField(name = "headersJson", type = BizField.FieldType.JSON)
    private String headersJson;

    @TableField("body")
    @BizField(name = "body", type = BizField.FieldType.JSON)
    private String body;

    @TableField("concurrency")
    @BizField(name = "concurrency", type = BizField.FieldType.INTEGER)
    private Integer concurrency;

    @TableField("duration_sec")
    @BizField(name = "durationSec", type = BizField.FieldType.INTEGER)
    private Integer durationSec;

    @TableField("ramp_sec")
    @BizField(name = "rampSec", type = BizField.FieldType.INTEGER)
    private Integer rampSec;

    @TableField("timeout_ms")
    @BizField(name = "timeoutMs", type = BizField.FieldType.INTEGER)
    private Integer timeoutMs;

    @TableField("expected_status")
    @BizField(name = "expectedStatus", type = BizField.FieldType.INTEGER)
    private Integer expectedStatus;

    @TableField("max_error_rate_percent")
    @BizField(name = "maxErrorRatePercent", type = BizField.FieldType.DECIMAL)
    private Double maxErrorRatePercent;

    @TableField("max_p95_ms")
    @BizField(name = "maxP95Ms", type = BizField.FieldType.INTEGER)
    private Integer maxP95Ms;

    @TableField("baseline_max_p95_increase_percent")
    @BizField(name = "baselineMaxP95IncreasePercent", type = BizField.FieldType.DECIMAL)
    private Double baselineMaxP95IncreasePercent;

    @TableField("enabled")
    @BizField(name = "enabled", type = BizField.FieldType.INTEGER)
    private Integer enabled;

    @TableField("owner")
    @BizField(name = "owner", type = BizField.FieldType.STRING)
    private String owner;

    @TableField("tenant_code")
    @BizField(name = "tenantCode", type = BizField.FieldType.STRING)
    private String tenantCode;

    @TableField("gmt_create")
    @BizField(name = "gmtCreate", type = BizField.FieldType.DATETIME)
    private Date gmtCreate;

    @TableField("gmt_modified")
    @BizField(name = "gmtModified", type = BizField.FieldType.DATETIME)
    private Date gmtModified;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public String getHeadersJson() {
        return headersJson;
    }

    public void setHeadersJson(String headersJson) {
        this.headersJson = headersJson;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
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

    public Integer getRampSec() {
        return rampSec;
    }

    public void setRampSec(Integer rampSec) {
        this.rampSec = rampSec;
    }

    public Integer getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Integer timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public Integer getExpectedStatus() {
        return expectedStatus;
    }

    public void setExpectedStatus(Integer expectedStatus) {
        this.expectedStatus = expectedStatus;
    }

    public Double getMaxErrorRatePercent() {
        return maxErrorRatePercent;
    }

    public void setMaxErrorRatePercent(Double maxErrorRatePercent) {
        this.maxErrorRatePercent = maxErrorRatePercent;
    }

    public Integer getMaxP95Ms() {
        return maxP95Ms;
    }

    public void setMaxP95Ms(Integer maxP95Ms) {
        this.maxP95Ms = maxP95Ms;
    }

    public Double getBaselineMaxP95IncreasePercent() {
        return baselineMaxP95IncreasePercent;
    }

    public void setBaselineMaxP95IncreasePercent(Double baselineMaxP95IncreasePercent) {
        this.baselineMaxP95IncreasePercent = baselineMaxP95IncreasePercent;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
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

    public Date getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(Date gmtModified) {
        this.gmtModified = gmtModified;
    }
}
