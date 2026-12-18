package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.contest.mapper.RegistrationMapper;
import com.ruoyi.contest.review.*;
import static com.ruoyi.contest.tenant.SchoolContext.*;

@RestController
@RequestMapping("/contest/review/plan")
@PreAuthorize("@ss.hasPermi('contest:review:plan')")
public class ReviewPlanController extends BaseController {
    @Autowired private ReviewPlanService plans;
    @Autowired private RegistrationMapper events;

    @GetMapping
    public AjaxResult library() {
        var data=new java.util.HashMap<>(plans.library());
        data.put("events",events.events(getUserId(),getLoginUser().getUser().isAdmin()));
        data.put("schoolCode",getSchoolCode());
        data.put("contestCode",getContestCode());
        return success(data);
    }

    @PostMapping("/template")
    public AjaxResult template(@RequestBody ReviewPlan plan) {
        plans.template(plan);
        return success();
    }

    @PutMapping("/{track}")
    public AjaxResult publish(@PathVariable String track,@RequestBody ReviewPlan plan) {
        plans.publish(track,plan);
        return success();
    }
}
