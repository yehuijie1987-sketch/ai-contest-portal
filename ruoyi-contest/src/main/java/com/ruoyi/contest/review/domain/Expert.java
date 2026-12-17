package com.ruoyi.contest.review.domain;

import java.util.Date;

/** 评审专家档案 biz_expert */
public class Expert {
    public Long schoolId;
    public Long contestId;
    public Long expertId;
    public Long userId;
    public String realName;
    public String category;
    public String unit;
    public Long groupId;
    public Date createTime;
    /** 展示辅助 */
    public String groupName;
    public String userName;

    public Long getExpertId() { return expertId; } public void setExpertId(Long v) { expertId = v; }
    public Long getUserId() { return userId; } public void setUserId(Long v) { userId = v; }
    public String getRealName() { return realName; } public void setRealName(String v) { realName = v; }
    public String getCategory() { return category; } public void setCategory(String v) { category = v; }
    public String getUnit() { return unit; } public void setUnit(String v) { unit = v; }
    public Long getGroupId() { return groupId; } public void setGroupId(Long v) { groupId = v; }
    public Date getCreateTime() { return createTime; } public void setCreateTime(Date v) { createTime = v; }
    public String getGroupName() { return groupName; } public void setGroupName(String v) { groupName = v; }
    public String getUserName() { return userName; } public void setUserName(String v) { userName = v; }
}