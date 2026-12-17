package com.ruoyi.contest.review.domain;

import java.util.List;

/** 自动划奖应用结果。字段名与原划奖接口 JSON 保持一致。 */
public class AwardApplyResult {
    public Integer count;
    public List<AwardPlanRow> rows;
    public List<String> warnings;

    public Integer getCount() { return count; }
    public void setCount(Integer count) { this.count = count; }
    public List<AwardPlanRow> getRows() { return rows; }
    public void setRows(List<AwardPlanRow> rows) { this.rows = rows; }
    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }
}
