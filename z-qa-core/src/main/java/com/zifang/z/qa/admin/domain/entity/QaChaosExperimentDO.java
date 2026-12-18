package com.zifang.z.qa.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.util.Date;

@BizModel(name = "z_qa_chaos_experiment", module = "z-qa", description = "z_qa_chaos_experiment")
@TableName("z_qa_chaos_experiment")
public class QaChaosExperimentDO implements Serializable {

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

    @TableField("target_pattern")
    @BizField(name = "targetPattern", type = BizField.FieldType.STRING)
    private String targetPattern;

    @TableField("method")
    @BizField(name = "method", type = BizField.FieldType.STRING)
    private String method;

    @TableField("fault_type")
    @BizField(name = "faultType", type = BizField.FieldType.STRING)
    private String faultType;

    @TableField("fault_params")
    @BizField(name = "faultParams", type = BizField.FieldType.JSON)
    private String faultParams;

    @TableField("rate_percent")
    @BizField(name = "ratePercent", type = BizField.FieldType.INTEGER)
    private Integer ratePercent;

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

    public String getTargetPattern() {
        return targetPattern;
    }

    public void setTargetPattern(String targetPattern) {
        this.targetPattern = targetPattern;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getFaultType() {
        return faultType;
    }

    public void setFaultType(String faultType) {
        this.faultType = faultType;
    }

    public String getFaultParams() {
        return faultParams;
    }

    public void setFaultParams(String faultParams) {
        this.faultParams = faultParams;
    }

    public Integer getRatePercent() {
        return ratePercent;
    }

    public void setRatePercent(Integer ratePercent) {
        this.ratePercent = ratePercent;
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
