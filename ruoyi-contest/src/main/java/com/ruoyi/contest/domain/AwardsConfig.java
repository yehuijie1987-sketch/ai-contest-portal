package com.ruoyi.contest.domain;

import java.util.Date;

/** 奖项配置 biz_awards_config */
public class AwardsConfig {
    public Long schoolId;
    public Long contestId;
    public Long awardId;
    public String awardName;
    public String awardLevel;
    public String track;
    public Integer quota;
    public String description;
    public Integer sortOrder;
    public String status;
    public Date createTime;
    public Date updateTime;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }
    public Long getContestId() { return contestId; }
    public void setContestId(Long contestId) { this.contestId = contestId; }
    public Long getAwardId() { return awardId; }
    public void setAwardId(Long awardId) { this.awardId = awardId; }
    public String getAwardName() { return awardName; }
    public void setAwardName(String awardName) { this.awardName = awardName; }
    public String getAwardLevel() { return awardLevel; }
    public void setAwardLevel(String awardLevel) { this.awardLevel = awardLevel; }
    public String getTrack() { return track; }
    public void setTrack(String track) { this.track = track; }
    public Integer getQuota() { return quota; }
    public void setQuota(Integer quota) { this.quota = quota; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
