package com.ruoyi.contest.domain;

import java.util.Date;

/** 参赛确认 biz_contest_confirm */
public class ContestConfirm {
    public Boolean needsActivation;
    public Boolean credentialPending;
    public Boolean initialAccount;
    public Long schoolId;
    public Long contestId;
    public Long teamId;
    public String teamName;
    public Long leaderId;
    public String invite;
    public Long confirmId;
    public String userName;
    public String source;
    public Long userId;
    public String realName;
    public String studentNo;
    public String college;
    public String phone;
    public String confirmStatus;
    public Date confirmTime;
    public Date quitTime;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }
    public Long getContestId() { return contestId; }
    public void setContestId(Long contestId) { this.contestId = contestId; }
    public Long getConfirmId() { return confirmId; }
    public void setConfirmId(Long confirmId) { this.confirmId = confirmId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }
    public String getCollege() { return college; }
    public void setCollege(String college) { this.college = college; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getConfirmStatus() { return confirmStatus; }
    public void setConfirmStatus(String confirmStatus) { this.confirmStatus = confirmStatus; }
    public Date getConfirmTime() { return confirmTime; }
    public void setConfirmTime(Date confirmTime) { this.confirmTime = confirmTime; }
    public Date getQuitTime() { return quitTime; }
    public void setQuitTime(Date quitTime) { this.quitTime = quitTime; }
}
