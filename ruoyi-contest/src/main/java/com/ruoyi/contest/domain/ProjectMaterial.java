package com.ruoyi.contest.domain;

import java.util.Date;

/** 作品过程材料 biz_project_material */
public class ProjectMaterial {
    public Long schoolId;
    public Long contestId;
    public Long materialId;
    public Long projectId;
    public String materialName;
    public String fileUrl;
    public String fileType;
    public Integer sortOrder;
    public Date createTime;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getMaterialId() { return materialId; }
    public void setMaterialId(Long materialId) { this.materialId = materialId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getMaterialName() { return materialName; }
    public void setMaterialName(String materialName) { this.materialName = materialName; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
