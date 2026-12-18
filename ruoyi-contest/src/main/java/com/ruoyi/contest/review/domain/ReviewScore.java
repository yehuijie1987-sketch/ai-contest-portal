package com.ruoyi.contest.review.domain;

import java.math.BigDecimal;
import java.util.Date;

/** 专家评分 biz_review_score */
public class ReviewScore {
    public Long schoolId;
    public Long contestId;
    public Long scoreId;
    public int planVersion, expertWeight=1;
    public Long projectId;
    public Long expertId;
    public String subs;
    public BigDecimal d1, d2, d3, d4, d5, d6;
    public BigDecimal total;
    public String deductions;
    public Integer deductionTotal;
    public String redlines;
    public String redlineNote;
    public String comment;
    public Date createTime;
    public Date updateTime;
    /** 展示辅助 */
    public String projectName;
    public String projectTrack;
    public String expertName;

    public Long getScoreId() { return scoreId; } public void setScoreId(Long v) { scoreId = v; }
    public Long getProjectId() { return projectId; } public void setProjectId(Long v) { projectId = v; }
    public Long getExpertId() { return expertId; } public void setExpertId(Long v) { expertId = v; }
    public String getSubs() { return subs; } public void setSubs(String v) { subs = v; }
    public BigDecimal getD1() { return d1; } public void setD1(BigDecimal v) { d1 = v; }
    public BigDecimal getD2() { return d2; } public void setD2(BigDecimal v) { d2 = v; }
    public BigDecimal getD3() { return d3; } public void setD3(BigDecimal v) { d3 = v; }
    public BigDecimal getD4() { return d4; } public void setD4(BigDecimal v) { d4 = v; }
    public BigDecimal getD5() { return d5; } public void setD5(BigDecimal v) { d5 = v; }
    public BigDecimal getD6() { return d6; } public void setD6(BigDecimal v) { d6 = v; }
    public BigDecimal getTotal() { return total; } public void setTotal(BigDecimal v) { total = v; }
    public String getDeductions() { return deductions; } public void setDeductions(String v) { deductions = v; }
    public Integer getDeductionTotal() { return deductionTotal; } public void setDeductionTotal(Integer v) { deductionTotal = v; }
    public String getRedlines() { return redlines; } public void setRedlines(String v) { redlines = v; }
    public String getRedlineNote() { return redlineNote; } public void setRedlineNote(String v) { redlineNote = v; }
    public String getComment() { return comment; } public void setComment(String v) { comment = v; }
    public Date getCreateTime() { return createTime; } public void setCreateTime(Date v) { createTime = v; }
    public Date getUpdateTime() { return updateTime; } public void setUpdateTime(Date v) { updateTime = v; }
    public String getProjectName() { return projectName; } public void setProjectName(String v) { projectName = v; }
    public String getProjectTrack() { return projectTrack; } public void setProjectTrack(String v) { projectTrack = v; }
    public String getExpertName() { return expertName; } public void setExpertName(String v) { expertName = v; }
}