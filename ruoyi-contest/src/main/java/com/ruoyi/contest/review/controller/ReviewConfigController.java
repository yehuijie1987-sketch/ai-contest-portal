package com.ruoyi.contest.review.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.contest.review.ReviewConfig;

/** 公开 · 评分口径配置（前端打分表渲染用） */
@Anonymous
@RestController
@RequestMapping("/portal/review")
public class ReviewConfigController extends BaseController {

    @GetMapping("/config")
    public AjaxResult config(@RequestParam(defaultValue = "A") String track) {
        List<ReviewConfig.Dim> dims = ReviewConfig.dimsOf(track);
        List<Map<String, Object>> dimList = new ArrayList<>();
        for (ReviewConfig.Dim d : dims) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", d.name); m.put("max", d.max); m.put("desc", d.desc); m.put("ev", d.ev);
            m.put("bands", ReviewConfig.bandRanges(d.max));
            dimList.add(m);
        }
        Map<String, Object> r = new HashMap<>();
        r.put("track", track);
        r.put("dimensions", dimList);
        r.put("totalMax", ReviewConfig.totalMax(track));
        r.put("deductions", ReviewConfig.DEDUCTIONS);
        r.put("redlines", ReviewConfig.REDLINES);
        r.put("bandLabels", ReviewConfig.BAND_LABELS);
        r.put("evLabels", java.util.Map.of("work", "看作品", "material", "看材料", "declare", "声明核验"));
        return success(r);
    }
}