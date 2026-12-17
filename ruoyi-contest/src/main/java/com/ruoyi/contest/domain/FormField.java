package com.ruoyi.contest.domain;

import java.util.Date;
import java.util.List;

/** 动态表单字段 biz_form_field */
public class FormField {
    public Long schoolId;
    public Long contestId;
    public Long fieldId;
    public String fieldKey;
    public String fieldLabel;
    public String fieldType;
    public String required;
    public String placeholder;
    public String track;
    public Integer sortOrder;
    public String status;
    public Integer maxLength;
    public Date createTime;
    public Date updateTime;

    /** 选项列表（非表字段） */
    public List<FormOption> options;

    // ---- getters/setters（Spring MVC 查询参数绑定所需）----
    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }
    public Long getContestId() { return contestId; }
    public void setContestId(Long contestId) { this.contestId = contestId; }
    public Long getFieldId() { return fieldId; }
    public void setFieldId(Long fieldId) { this.fieldId = fieldId; }
    public String getFieldKey() { return fieldKey; }
    public void setFieldKey(String fieldKey) { this.fieldKey = fieldKey; }
    public String getFieldLabel() { return fieldLabel; }
    public void setFieldLabel(String fieldLabel) { this.fieldLabel = fieldLabel; }
    public String getFieldType() { return fieldType; }
    public void setFieldType(String fieldType) { this.fieldType = fieldType; }
    public String getRequired() { return required; }
    public void setRequired(String required) { this.required = required; }
    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String placeholder) { this.placeholder = placeholder; }
    public String getTrack() { return track; }
    public void setTrack(String track) { this.track = track; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getMaxLength() { return maxLength; }
    public void setMaxLength(Integer maxLength) { this.maxLength = maxLength; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    public List<FormOption> getOptions() { return options; }
    public void setOptions(List<FormOption> options) { this.options = options; }
}
