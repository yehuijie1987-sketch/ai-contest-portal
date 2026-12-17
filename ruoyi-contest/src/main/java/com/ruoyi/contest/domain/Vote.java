package com.ruoyi.contest.domain;

import java.util.Date;

/** 投票明细 biz_vote */
public class Vote {
    public Long schoolId;
    public Long contestId;
    public Long voteId;
    public Long projectId;
    public Long userId;
    public String status;
    public String ip;
    public String deviceId;
    public Date voteTime;
    public Date revokeTime;

    /** 展示辅助（非表字段） */
    public String projectName;
    public String nickName;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getVoteId() { return voteId; }
    public void setVoteId(Long voteId) { this.voteId = voteId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public Date getVoteTime() { return voteTime; }
    public void setVoteTime(Date voteTime) { this.voteTime = voteTime; }
    public Date getRevokeTime() { return revokeTime; }
    public void setRevokeTime(Date revokeTime) { this.revokeTime = revokeTime; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public String getNickName() { return nickName; }
    public void setNickName(String nickName) { this.nickName = nickName; }
}
