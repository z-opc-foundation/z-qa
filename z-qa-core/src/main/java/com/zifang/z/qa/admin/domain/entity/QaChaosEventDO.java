package com.zifang.z.qa.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.util.Date;

@BizModel(name = "z_qa_chaos_event", module = "z-qa", description = "z_qa_chaos_event")
@TableName("z_qa_chaos_event")
public class QaChaosEventDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "id", type = BizField.FieldType.INTEGER)
    private Long id;

    @TableField("experiment_id")
    @BizField(name = "experimentId", type = BizField.FieldType.INTEGER)
    private Long experimentId;

    @TableField("experiment_code")
    @BizField(name = "experimentCode", type = BizField.FieldType.STRING)
    private String experimentCode;

    @TableField("fault_type")
    @BizField(name = "faultType", type = BizField.FieldType.STRING)
    private String faultType;

    @TableField("target_method")
    @BizField(name = "targetMethod", type = BizField.FieldType.STRING)
    private String targetMethod;

    @TableField("target_url")
    @BizField(name = "targetUrl", type = BizField.FieldType.STRING)
    private String targetUrl;

    @TableField("step_no")
    @BizField(name = "stepNo", type = BizField.FieldType.INTEGER)
    private Integer stepNo;

    @TableField("step_name")
    @BizField(name = "stepName", type = BizField.FieldType.STRING)
    private String stepName;

    @TableField("detail")
    @BizField(name = "detail", type = BizField.FieldType.STRING)
    private String detail;

    @TableField("gmt_create")
    @BizField(name = "gmtCreate", type = BizField.FieldType.DATETIME)
    private Date gmtCreate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getExperimentId() {
        return experimentId;
    }

    public void setExperimentId(Long experimentId) {
        this.experimentId = experimentId;
    }

    public String getExperimentCode() {
        return experimentCode;
    }

    public void setExperimentCode(String experimentCode) {
        this.experimentCode = experimentCode;
    }

    public String getFaultType() {
        return faultType;
    }

    public void setFaultType(String faultType) {
        this.faultType = faultType;
    }

    public String getTargetMethod() {
        return targetMethod;
    }

    public void setTargetMethod(String targetMethod) {
        this.targetMethod = targetMethod;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public void setTargetUrl(String targetUrl) {
        this.targetUrl = targetUrl;
    }

    public Integer getStepNo() {
        return stepNo;
    }

    public void setStepNo(Integer stepNo) {
        this.stepNo = stepNo;
    }

    public String getStepName() {
        return stepName;
    }

    public void setStepName(String stepName) {
        this.stepName = stepName;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Date getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(Date gmtCreate) {
        this.gmtCreate = gmtCreate;
    }
}
