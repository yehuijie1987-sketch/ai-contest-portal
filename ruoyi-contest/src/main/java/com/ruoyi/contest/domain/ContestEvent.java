package com.ruoyi.contest.domain;

import java.util.Date;

/** 学校下属赛事 biz_contest_event */
public class ContestEvent {
    public Long contestId;
    public Long schoolId;
    public String contestCode;
    public String contestName;
    public String status;
    public String remark;
    public Date createTime;
    public Date updateTime;

    public Long getContestId() { return contestId; }
    public void setContestId(Long contestId) { this.contestId = contestId; }
    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }
    public String getContestCode() { return contestCode; }
    public void setContestCode(String contestCode) { this.contestCode = contestCode; }
    public String getContestName() { return contestName; }
    public void setContestName(String contestName) { this.contestName = contestName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
