package com.ruoyi.contest.review.domain;

import java.math.BigDecimal;

/** 自动划奖预览行。字段名与原划奖接口 JSON 保持一致。 */
public class AwardPlanRow {
    public Long projectId;
    public String projectName;
    public String track;
    public Long awardId;
    public String awardName;
    public String awardLevel;
    public BigDecimal finalScore;
    public Integer rankNo;

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public String getTrack() { return track; }
    public void setTrack(String track) { this.track = track; }
    public Long getAwardId() { return awardId; }
    public void setAwardId(Long awardId) { this.awardId = awardId; }
    public String getAwardName() { return awardName; }
    public void setAwardName(String awardName) { this.awardName = awardName; }
    public String getAwardLevel() { return awardLevel; }
    public void setAwardLevel(String awardLevel) { this.awardLevel = awardLevel; }
    public BigDecimal getFinalScore() { return finalScore; }
    public void setFinalScore(BigDecimal finalScore) { this.finalScore = finalScore; }
    public Integer getRankNo() { return rankNo; }
    public void setRankNo(Integer rankNo) { this.rankNo = rankNo; }
}
