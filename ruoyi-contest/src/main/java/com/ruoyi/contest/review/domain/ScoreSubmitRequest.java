package com.ruoyi.contest.review.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonAlias;

/** 专家评分提交请求，字段与现有前端协议保持一致 */
public class ScoreSubmitRequest {
    public int version;
    public List<SubScore> subs = new ArrayList<>();
    public List<String> deductions = new ArrayList<>();
    public List<Integer> redlines = new ArrayList<>();
    @JsonAlias("redline_note")
    public String redlineNote;
    public String comment;

    public static class SubScore {
        public BigDecimal v;
        public Boolean miss;
    }
}
