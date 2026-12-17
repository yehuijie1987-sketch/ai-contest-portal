package com.ruoyi.contest.review.domain;

import java.util.List;

/** 自动划奖预览。字段名与原划奖接口 JSON 保持一致。 */
public class AwardPlan {
    public List<AwardPlanRow> rows;
    public List<String> warnings;
    public Integer eligibleCount;
    public String rule;

    public List<AwardPlanRow> getRows() { return rows; }
    public void setRows(List<AwardPlanRow> rows) { this.rows = rows; }
    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }
    public Integer getEligibleCount() { return eligibleCount; }
    public void setEligibleCount(Integer eligibleCount) { this.eligibleCount = eligibleCount; }
    public String getRule() { return rule; }
    public void setRule(String rule) { this.rule = rule; }
}
