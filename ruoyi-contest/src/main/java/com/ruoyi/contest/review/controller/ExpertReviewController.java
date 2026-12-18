package com.ruoyi.contest.review.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.review.BlindReviewService;
import com.ruoyi.contest.review.ReviewScoringService;
import com.ruoyi.contest.review.domain.Expert;
import com.ruoyi.contest.review.domain.ScoreSubmitRequest;
import com.ruoyi.contest.review.mapper.ExpertMapper;

/** 专家工作台 · 打分接口（登录专家） */
@RestController
@RequestMapping("/portal/expert")
public class ExpertReviewController extends BaseController {

    @Autowired private BlindReviewService blindReviewService;
    @Autowired private ReviewScoringService scoringService;
    @Autowired private ExpertMapper expertMapper;

    @Autowired private com.ruoyi.contest.mapper.ProjectMaterialMapper materials;

    @GetMapping("/materials/{id}")
    public AjaxResult materials(@PathVariable Long id) {
        blindReviewService.workForExpert(SecurityUtils.getUserId(),id);
        return success(materials.selectByProject(id).stream().map(m->m.fileUrl).toList());
    }

    @GetMapping("/me")
    public AjaxResult me() {
        Expert e = expertMapper.selectByUserId(SecurityUtils.getUserId());
        if (e == null) return error("您不是评审专家");
        return success(e);
    }

    @GetMapping("/my-works")
    public AjaxResult myWorks() {
        return success(blindReviewService.myWorks(SecurityUtils.getUserId()));
    }

    @GetMapping("/score/{projectId}")
    public AjaxResult myScore(@PathVariable Long projectId) {
        return success(scoringService.myScore(SecurityUtils.getUserId(), projectId));
    }

    @GetMapping("/work/{projectId}")
    public AjaxResult work(@PathVariable Long projectId) {
        return success(blindReviewService.workForExpert(SecurityUtils.getUserId(), projectId));
    }

    @PostMapping("/score/{projectId}")
    public AjaxResult submit(@PathVariable Long projectId, @RequestBody ScoreSubmitRequest body) {
        return success(scoringService.submitScore(SecurityUtils.getUserId(), projectId, body));
    }
}
