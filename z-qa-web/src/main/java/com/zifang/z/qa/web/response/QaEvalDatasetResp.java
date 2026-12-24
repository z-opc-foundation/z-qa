package com.zifang.z.qa.web.response;

import java.io.Serializable;
import java.util.Date;

/** LLM 评测集出参 */
public class QaEvalDatasetResp implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String code;

    private String name;

    private String description;

    private String targetUrl;

    private String model;

    private String headersJson;

    private String promptTemplate;

    private String judgeType;

    private String judgeConfig;

    private Double passThreshold;

    private Double maxRegressionDrop;

    private Integer timeoutMs;

    private Integer enabled;

    private String owner;

    private String tenantCode;

    private Date gmtCreate;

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

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getHeadersJson() {
        return headersJson;
    }

    public void setHeadersJson(String headersJson) {
        this.headersJson = headersJson;
    }

    public String getPromptTemplate() {
        return promptTemplate;
    }

    public void setPromptTemplate(String promptTemplate) {
        this.promptTemplate = promptTemplate;
    }

    public String getJudgeType() {
        return judgeType;
    }

    public void setJudgeType(String judgeType) {
        this.judgeType = judgeType;
    }

    public String getJudgeConfig() {
        return judgeConfig;
    }

    public void setJudgeConfig(String judgeConfig) {
        this.judgeConfig = judgeConfig;
    }

    public Double getPassThreshold() {
        return passThreshold;
    }

    public void setPassThreshold(Double passThreshold) {
        this.passThreshold = passThreshold;
    }

    public Double getMaxRegressionDrop() {
        return maxRegressionDrop;
    }

    public void setMaxRegressionDrop(Double maxRegressionDrop) {
        this.maxRegressionDrop = maxRegressionDrop;
    }

    public Integer getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Integer timeoutMs) {
        this.timeoutMs = timeoutMs;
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
