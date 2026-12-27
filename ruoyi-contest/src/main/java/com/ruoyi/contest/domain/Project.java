package com.ruoyi.contest.domain;

import java.util.Date;

/** 参赛作品 biz_project */
public class Project {
    public Long schoolId;
    public Long contestId;
    public Long teamId;
    public Integer revision;
    public Long projectId;
    public String projectName;
    public String shareCode;
    public Long userId;
    public String leaderName;
    public String leaderNo;
    public String teamMembers;
    public String track;
    public String direction;
    public String teacherName;
    public String summary;
    public String coverUrl;
    public String demoUrl;
    public String workUrl;
    public String materialUrl;
    public String formData;
    public String status;
    public String returnReason;
    public Integer voteCount;
    public Integer favoriteCount;
    public Integer viewCount;
    public String shelfStatus;
    public Date submitTime;
    public String reviewSyncStatus;
    public Date reviewSyncTime;
    public String delFlag;
    public String createBy;
    public Date createTime;
    public String updateBy;
    public Date updateTime;
    public String remark;

    /** 评审模块字段 */
    public Long reviewGroupId;
    public String reviewStatus;
    public String dqReason;
    public java.math.BigDecimal finalScore;

    /** 查询辅助（非表字段） */
    public String keyword;
    public Boolean favorited;
    public Boolean plazaFlag;
    public Boolean orderByVote;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public String getShareCode() { return shareCode; }
    public void setShareCode(String shareCode) { this.shareCode = shareCode; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getLeaderName() { return leaderName; }
    public void setLeaderName(String leaderName) { this.leaderName = leaderName; }
    public String getLeaderNo() { return leaderNo; }
    public void setLeaderNo(String leaderNo) { this.leaderNo = leaderNo; }
    public String getTeamMembers() { return teamMembers; }
    public void setTeamMembers(String teamMembers) { this.teamMembers = teamMembers; }
    public String getTrack() { return track; }
    public void setTrack(String track) { this.track = track; }
    public String getDirection() { return direction; }
    public void setDirection(String direction) { this.direction = direction; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public String getDemoUrl() { return demoUrl; }
    public void setDemoUrl(String demoUrl) { this.demoUrl = demoUrl; }
    public String getWorkUrl() { return workUrl; }
    public void setWorkUrl(String workUrl) { this.workUrl = workUrl; }
    public String getMaterialUrl() { return materialUrl; }
    public void setMaterialUrl(String materialUrl) { this.materialUrl = materialUrl; }
    public String getFormData() { return formData; }
    public void setFormData(String formData) { this.formData = formData; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReturnReason() { return returnReason; }
    public void setReturnReason(String returnReason) { this.returnReason = returnReason; }
    public Integer getVoteCount() { return voteCount; }
    public void setVoteCount(Integer voteCount) { this.voteCount = voteCount; }
    public Integer getFavoriteCount() { return favoriteCount; }
    public void setFavoriteCount(Integer favoriteCount) { this.favoriteCount = favoriteCount; }
    public Integer getViewCount() { return viewCount; }
    public void setViewCount(Integer viewCount) { this.viewCount = viewCount; }
    public String getShelfStatus() { return shelfStatus; }
    public void setShelfStatus(String shelfStatus) { this.shelfStatus = shelfStatus; }
    public Date getSubmitTime() { return submitTime; }
    public void setSubmitTime(Date submitTime) { this.submitTime = submitTime; }
    public String getReviewSyncStatus() { return reviewSyncStatus; }
    public void setReviewSyncStatus(String reviewSyncStatus) { this.reviewSyncStatus = reviewSyncStatus; }
    public Date getReviewSyncTime() { return reviewSyncTime; }
    public void setReviewSyncTime(Date reviewSyncTime) { this.reviewSyncTime = reviewSyncTime; }
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public Boolean getFavorited() { return favorited; }
    public void setFavorited(Boolean favorited) { this.favorited = favorited; }
    public Boolean getPlazaFlag() { return plazaFlag; }
    public void setPlazaFlag(Boolean plazaFlag) { this.plazaFlag = plazaFlag; }
    public Boolean getOrderByVote() { return orderByVote; }
    public void setOrderByVote(Boolean orderByVote) { this.orderByVote = orderByVote; }
    public Long getReviewGroupId() { return reviewGroupId; }
    public void setReviewGroupId(Long reviewGroupId) { this.reviewGroupId = reviewGroupId; }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }
    public String getDqReason() { return dqReason; }
    public void setDqReason(String dqReason) { this.dqReason = dqReason; }
    public java.math.BigDecimal getFinalScore() { return finalScore; }
    public void setFinalScore(java.math.BigDecimal finalScore) { this.finalScore = finalScore; }
}
