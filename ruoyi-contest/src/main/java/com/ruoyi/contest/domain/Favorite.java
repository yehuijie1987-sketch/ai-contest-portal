package com.ruoyi.contest.domain;

import java.util.Date;

/** 作品收藏 biz_favorite */
public class Favorite {
    public Long schoolId;
    public Long contestId;
    public Long favoriteId;
    public Long projectId;
    public Long userId;
    public Date createTime;

    /** 展示辅助（非表字段） */
    public String projectName;
    public String coverUrl;
    public String track;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getFavoriteId() { return favoriteId; }
    public void setFavoriteId(Long favoriteId) { this.favoriteId = favoriteId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public String getTrack() { return track; }
    public void setTrack(String track) { this.track = track; }
}
