package com.ruoyi.contest.review.domain;

import java.util.Date;

/** 专家评审小组 biz_expert_group */
public class ExpertGroup {
    public Long schoolId;
    public Long contestId;
    public Long groupId;
    public String groupName;
    public Date createTime;
    public Integer memberCount;
    public Integer workCount;

    public Long getGroupId() { return groupId; } public void setGroupId(Long v) { groupId = v; }
    public String getGroupName() { return groupName; } public void setGroupName(String v) { groupName = v; }
    public Date getCreateTime() { return createTime; } public void setCreateTime(Date v) { createTime = v; }
    public Integer getMemberCount() { return memberCount; } public void setMemberCount(Integer v) { memberCount = v; }
    public Integer getWorkCount() { return workCount; } public void setWorkCount(Integer v) { workCount = v; }
}