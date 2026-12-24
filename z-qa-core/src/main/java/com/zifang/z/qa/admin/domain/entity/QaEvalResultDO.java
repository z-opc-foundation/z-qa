package com.zifang.z.qa.admin.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.util.Date;

@BizModel(name = "z_qa_eval_result", module = "z-qa", description = "z_qa_eval_result")
@TableName("z_qa_eval_result")
public class QaEvalResultDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "id", type = BizField.FieldType.INTEGER)
    private Long id;

    @TableField("run_id")
    @BizField(name = "runId", type = BizField.FieldType.INTEGER)
    private Long runId;

    @TableField("case_id")
    @BizField(name = "caseId", type = BizField.FieldType.INTEGER)
    private Long caseId;

    @TableField("case_name")
    @BizField(name = "caseName", type = BizField.FieldType.STRING)
    private String caseName;

    @TableField("input_text")
    @BizField(name = "inputText", type = BizField.FieldType.TEXT)
    private String inputText;

    @TableField("expected_output")
    @BizField(name = "expectedOutput", type = BizField.FieldType.TEXT)
    private String expectedOutput;

    @TableField("actual_output")
    @BizField(name = "actualOutput", type = BizField.FieldType.TEXT)
    private String actualOutput;

    @TableField("passed")
    @BizField(name = "passed", type = BizField.FieldType.INTEGER)
    private Integer passed;

    @TableField("score")
    @BizField(name = "score", type = BizField.FieldType.DECIMAL)
    private Double score;

    @TableField("judge_detail")
    @BizField(name = "judgeDetail", type = BizField.FieldType.JSON)
    private String judgeDetail;

    @TableField("latency_ms")
    @BizField(name = "latencyMs", type = BizField.FieldType.INTEGER)
    private Long latencyMs;

    @TableField("tokens")
    @BizField(name = "tokens", type = BizField.FieldType.INTEGER)
    private Long tokens;

    @TableField("error_message")
    @BizField(name = "errorMessage", type = BizField.FieldType.STRING)
    private String errorMessage;

    @TableField("gmt_create")
    @BizField(name = "gmtCreate", type = BizField.FieldType.DATETIME)
    private Date gmtCreate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRunId() {
        return runId;
    }

    public void setRunId(Long runId) {
        this.runId = runId;
    }

    public Long getCaseId() {
        return caseId;
    }

    public void setCaseId(Long caseId) {
        this.caseId = caseId;
    }

    public String getCaseName() {
        return caseName;
    }

    public void setCaseName(String caseName) {
        this.caseName = caseName;
    }

    public String getInputText() {
        return inputText;
    }

    public void setInputText(String inputText) {
        this.inputText = inputText;
    }

    public String getExpectedOutput() {
        return expectedOutput;
    }

    public void setExpectedOutput(String expectedOutput) {
        this.expectedOutput = expectedOutput;
    }

    public String getActualOutput() {
        return actualOutput;
    }

    public void setActualOutput(String actualOutput) {
        this.actualOutput = actualOutput;
    }

    public Integer getPassed() {
        return passed;
    }

    public void setPassed(Integer passed) {
        this.passed = passed;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public String getJudgeDetail() {
        return judgeDetail;
    }

    public void setJudgeDetail(String judgeDetail) {
        this.judgeDetail = judgeDetail;
    }

    public Long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public Long getTokens() {
        return tokens;
    }

    public void setTokens(Long tokens) {
        this.tokens = tokens;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Date getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(Date gmtCreate) {
        this.gmtCreate = gmtCreate;
    }
}
