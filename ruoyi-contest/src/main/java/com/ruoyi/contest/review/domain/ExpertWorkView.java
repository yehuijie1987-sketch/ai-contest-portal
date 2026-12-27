package com.ruoyi.contest.review.domain;

import java.util.Date;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.contest.domain.Project;

/** 专家盲评作品视图：编译期固定可暴露字段，不包含学生、团队和指导教师身份 */
public class ExpertWorkView {
    public Long projectId;
    public String projectName;
    public String author;
    public boolean finalized;
    public String track;
    public String direction;
    public String summary;
    public String demoUrl;
    public String workUrl;
    public String materialUrl;
    public String coverUrl;
    public String status;
    public String reviewStatus;
    public Long reviewGroupId;
    public Date submitTime;
    public Integer voteCount;
    public Integer viewCount;
    public String formData;

    public static ExpertWorkView from(Project p) {
        ExpertWorkView r = new ExpertWorkView();
        r.projectId = p.projectId; r.projectName = p.projectName; r.track = p.track;
        r.direction = p.direction; r.summary = p.summary; r.demoUrl = p.demoUrl; r.workUrl = p.workUrl;
        r.materialUrl = p.materialUrl; r.coverUrl = p.coverUrl; r.status = p.status;
        r.reviewStatus = p.reviewStatus; r.reviewGroupId = p.reviewGroupId;
        r.submitTime = p.submitTime; r.voteCount = p.voteCount; r.viewCount = p.viewCount;
        if (StringUtils.isNotBlank(p.formData)) {
            try {
                JSONObject fd = JSON.parseObject(p.formData);
                JSONObject safe = new JSONObject();
                fd.forEach((k, v) -> {
                    if (!k.matches("(?i).*(name|姓名|学号|学院|手机|电话|联系|leader|member|college|student|contact|team).*")) safe.put(k, v);
                });
                r.formData = safe.toJSONString();
            } catch (Exception e) { r.formData = "{}"; }
        }
        r.finalized=p.finalScore!=null;
        return r;
    }
}
