package com.ruoyi.contest.review.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.contest.review.ReviewPlanService;

@Anonymous
@RestController
@RequestMapping("/portal/review")
public class ReviewConfigController extends BaseController {
    @Autowired private ReviewPlanService plans;

    @GetMapping("/config")
    public AjaxResult config(@RequestParam(defaultValue="A") String track) {
        return success(plans.get(track));
    }

    @GetMapping("/tracks")
    public AjaxResult tracks() { return success(plans.tracks()); }
}
