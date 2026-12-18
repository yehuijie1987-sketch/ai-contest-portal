package com.ruoyi.contest.review.controller;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.contest.review.AwardAllocationService;
import com.ruoyi.contest.review.ReviewAssignmentService;
import com.ruoyi.contest.review.ReviewFinalizationService;
import com.ruoyi.contest.review.domain.Expert;
import com.ruoyi.contest.review.mapper.ExpertGroupMapper;
import com.ruoyi.contest.review.mapper.ExpertMapper;

/** 管理端 · 专家评审管理 */
@RestController
@RequestMapping("/contest/review")
public class ReviewAdminController extends BaseController {

    @Autowired private ReviewAssignmentService assignmentService;
    @Autowired private ReviewFinalizationService finalizationService;
    @Autowired private AwardAllocationService awardAllocationService;
    @Autowired private ExpertMapper expertMapper;
    @Autowired private ExpertGroupMapper groupMapper;

    @PreAuthorize("@ss.hasPermi('contest:review:expert')")
    @GetMapping("/expert/list")
    public TableDataInfo expertList(Expert query) {
        startPage();
        return getDataTable(expertMapper.selectList(query));
    }

    @PreAuthorize("@ss.hasPermi('contest:review:import')")
    @Log(title = "评审专家导入", businessType = BusinessType.INSERT)
    @PostMapping("/expert/import")
    public AjaxResult importExperts(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, String>> rows = (List<Map<String, String>>) body.get("rows");
        String pwd = body.get("password") == null ? "123456" : body.get("password").toString();
        return success(assignmentService.importExperts(rows, pwd));
    }

    @PreAuthorize("@ss.hasPermi('contest:review:reset')")
    @Log(title = "重置专家密码", businessType = BusinessType.UPDATE)
    @PostMapping("/expert/{id}/reset")
    public AjaxResult resetPwd(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String pwd = body == null || body.get("password") == null ? "123456" : body.get("password");
        assignmentService.resetExpertPassword(id, pwd);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:review:expert')")
    @Log(title = "移除专家", businessType = BusinessType.DELETE)
    @DeleteMapping("/expert/{id}")
    public AjaxResult removeExpert(@PathVariable Long id) {
        assignmentService.removeExpert(id);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:review:expert')")
    @GetMapping("/group/list")
    public AjaxResult groupList() { return success(groupMapper.selectAll()); }

    @PreAuthorize("@ss.hasPermi('contest:review:group')")
    @Log(title = "自动分组", businessType = BusinessType.INSERT)
    @PostMapping("/group/auto-form")
    public AjaxResult autoForm(@RequestParam(defaultValue="3") int size) { return success(assignmentService.autoFormGroups(size)); }

    @PreAuthorize("@ss.hasPermi('contest:review:group')")
    @Log(title = "删除评审组", businessType = BusinessType.DELETE)
    @DeleteMapping("/group/{id}")
    public AjaxResult removeGroup(@PathVariable Long id) {
        assignmentService.removeGroup(id);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:review:group')")
    @PostMapping("/expert/{id}/group")
    public AjaxResult setGroup(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        assignmentService.changeGroup(id, body.get("groupId"));
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:review:doassign')")
    @Log(title = "自动分配作品", businessType = BusinessType.UPDATE)
    @PostMapping("/auto-assign")
    public AjaxResult autoAssign(@RequestBody(required = false) Map<String, Object> body) {
        boolean reassign = body != null && Boolean.TRUE.equals(body.get("reassign"));
        return success(assignmentService.autoAssign(reassign));
    }

    @PreAuthorize("@ss.hasPermi('contest:review:board')")
    @GetMapping("/ranking")
    public AjaxResult ranking(@RequestParam(required = false) String track) {
        return success(finalizationService.ranking(track));
    }

    @PreAuthorize("@ss.hasPermi('contest:review:board')")
    @GetMapping("/work/{id}/scores")
    public AjaxResult workScores(@PathVariable Long id) {
        return success(finalizationService.workScores(id));
    }

    @PreAuthorize("@ss.hasPermi('contest:review:dq')")
    @Log(title = "否决复核", businessType = BusinessType.UPDATE)
    @PostMapping("/work/{id}/dq")
    public AjaxResult confirmDq(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean approve = Boolean.TRUE.equals(body.get("approve"));
        String reason = body.get("reason") == null ? "" : body.get("reason").toString();
        finalizationService.confirmDq(id, approve, reason);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:review:finalize')")
    @Log(title = "成绩定稿", businessType = BusinessType.UPDATE)
    @PostMapping("/work/{id}/finalize")
    public AjaxResult finalize(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        java.math.BigDecimal score = body != null && body.get("finalScore") != null ? new java.math.BigDecimal(body.get("finalScore").toString()) : null;
        String status = body != null && body.get("status") != null ? body.get("status").toString() : "shortlisted";
        finalizationService.finalize(id, score, status,body==null?"":java.util.Objects.toString(body.get("reason"),""));
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:review:finalize')")
    @PostMapping("/work/{id}/reopen")
    public AjaxResult reopen(@PathVariable Long id,@RequestBody Map<String,String> body) {
        finalizationService.reopen(id,body.get("reason"));
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:review:doassign')")
    @PostMapping("/work/{id}/assign")
    public AjaxResult assign(@PathVariable Long id,@RequestBody Map<String,Long> body) {
        assignmentService.assign(id,body.get("groupId"));
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:review:finalize')")
    @Log(title = "自动划奖预览", businessType = BusinessType.OTHER)
    @PostMapping("/auto-award/preview")
    public AjaxResult awardPreview() { return success(awardAllocationService.autoAwardPlan()); }

    @PreAuthorize("@ss.hasPermi('contest:review:finalize')")
    @Log(title = "自动划奖应用", businessType = BusinessType.UPDATE)
    @PostMapping("/auto-award/apply")
    public AjaxResult awardApply() { return success(awardAllocationService.autoAwardApply()); }
}
