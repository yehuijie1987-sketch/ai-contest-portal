package com.ruoyi.contest.domain;

import java.util.Date;

/** 作品操作日志 biz_project_log */
public class ProjectLog {
    public Long schoolId;
    public Long contestId;
    public Long logId;
    public Long projectId;
    public Long operUserId;
    public String operName;
    public String action;
    public String detail;
    public Date operTime;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getLogId() { return logId; }
    public void setLogId(Long logId) { this.logId = logId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getOperUserId() { return operUserId; }
    public void setOperUserId(Long operUserId) { this.operUserId = operUserId; }
    public String getOperName() { return operName; }
    public void setOperName(String operName) { this.operName = operName; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public Date getOperTime() { return operTime; }
    public void setOperTime(Date operTime) { this.operTime = operTime; }
}
