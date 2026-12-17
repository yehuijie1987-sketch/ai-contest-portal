package com.ruoyi.contest.domain;

import java.math.BigDecimal;
import java.util.Date;

/** 获奖结果 biz_award_result */
public class AwardResult {
    public Long schoolId;
    public Long contestId;
    public Long resultId;
    public Long projectId;
    public Long awardId;
    public BigDecimal finalScore;
    public Integer rankNo;
    public String publicityStatus;
    public Date createTime;
    public Date updateTime;

    /** 展示辅助（非表字段） */
    public String projectName;
    public String leaderName;
    public String track;
    public String awardName;
    public String awardLevel;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }
    public Long getContestId() { return contestId; }
    public void setContestId(Long contestId) { this.contestId = contestId; }
    public Long getResultId() { return resultId; }
    public void setResultId(Long resultId) { this.resultId = resultId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getAwardId() { return awardId; }
    public void setAwardId(Long awardId) { this.awardId = awardId; }
    public BigDecimal getFinalScore() { return finalScore; }
    public void setFinalScore(BigDecimal finalScore) { this.finalScore = finalScore; }
    public Integer getRankNo() { return rankNo; }
    public void setRankNo(Integer rankNo) { this.rankNo = rankNo; }
    public String getPublicityStatus() { return publicityStatus; }
    public void setPublicityStatus(String publicityStatus) { this.publicityStatus = publicityStatus; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public String getLeaderName() { return leaderName; }
    public void setLeaderName(String leaderName) { this.leaderName = leaderName; }
    public String getTrack() { return track; }
    public void setTrack(String track) { this.track = track; }
    public String getAwardName() { return awardName; }
    public void setAwardName(String awardName) { this.awardName = awardName; }
    public String getAwardLevel() { return awardLevel; }
    public void setAwardLevel(String awardLevel) { this.awardLevel = awardLevel; }
}
