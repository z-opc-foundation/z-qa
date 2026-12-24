package com.zifang.z.qa.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.util.Date;

@BizModel(name = "z_qa_eval_dataset", module = "z-qa", description = "z_qa_eval_dataset")
@TableName("z_qa_eval_dataset")
public class QaEvalDatasetDO implements Serializable {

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

    @TableField("model")
    @BizField(name = "model", type = BizField.FieldType.STRING)
    private String model;

    @TableField("headers_json")
    @BizField(name = "headersJson", type = BizField.FieldType.JSON)
    private String headersJson;

    @TableField("prompt_template")
    @BizField(name = "promptTemplate", type = BizField.FieldType.TEXT)
    private String promptTemplate;

    @TableField("judge_type")
    @BizField(name = "judgeType", type = BizField.FieldType.STRING)
    private String judgeType;

    @TableField("judge_config")
    @BizField(name = "judgeConfig", type = BizField.FieldType.JSON)
    private String judgeConfig;

    @TableField("pass_threshold")
    @BizField(name = "passThreshold", type = BizField.FieldType.DECIMAL)
    private Double passThreshold;

    @TableField("max_regression_drop")
    @BizField(name = "maxRegressionDrop", type = BizField.FieldType.DECIMAL)
    private Double maxRegressionDrop;

    @TableField("timeout_ms")
    @BizField(name = "timeoutMs", type = BizField.FieldType.INTEGER)
    private Integer timeoutMs;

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
