package com.ruoyi.contest.review.domain;

import java.util.Date;

/** 评分修订快照 biz_score_revision */
public class ScoreRevision {
    public Long schoolId;
    public Long contestId;
    public Long revisionId;
    public Long projectId;
    public Long expertId;
    public String snapshot;
    public Date createTime;

    public Long getRevisionId() { return revisionId; } public void setRevisionId(Long v) { revisionId = v; }
    public Long getProjectId() { return projectId; } public void setProjectId(Long v) { projectId = v; }
    public Long getExpertId() { return expertId; } public void setExpertId(Long v) { expertId = v; }
    public String getSnapshot() { return snapshot; } public void setSnapshot(String v) { snapshot = v; }
    public Date getCreateTime() { return createTime; } public void setCreateTime(Date v) { createTime = v; }
}