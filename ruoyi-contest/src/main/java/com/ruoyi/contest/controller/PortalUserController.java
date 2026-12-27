package com.ruoyi.contest.controller;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.domain.ProjectMaterial;
import com.ruoyi.contest.service.ContestService;
import com.ruoyi.contest.service.FavoriteService;
import com.ruoyi.contest.service.PodcastService;
import com.ruoyi.contest.service.ProjectService;
import com.ruoyi.contest.service.VoteService;
import jakarta.servlet.http.HttpServletRequest;

/** 门户登录用户接口（参赛/投稿/投票/收藏） */
@RestController
@RequestMapping("/portal/user")
public class PortalUserController extends BaseController {

    @Autowired
    private ContestService contestService;
    @Autowired
    private ProjectService projectService;
    @Autowired
    private VoteService voteService;
    @Autowired
    private FavoriteService favoriteService;
    @Autowired
    private PodcastService podcastService;

    @Autowired private com.ruoyi.contest.service.TeamService teams;

    @Autowired private com.ruoyi.contest.service.RosterService roster;

    @GetMapping("/roster")
    public AjaxResult roster() { return success(roster.mine()); }

    @PostMapping("/roster")
    public AjaxResult submitRoster(@RequestBody com.ruoyi.contest.service.RosterService.Form form,
            @RequestParam(defaultValue="false") boolean draft) {
        return success().put("state",roster.save(form,draft));
    }

    @PostMapping("/roster/withdraw")
    public AjaxResult withdraw() { roster.withdraw(); return success(); }

    @PutMapping("/team/contact")
    public AjaxResult contact(@RequestBody ContestConfirm input) {
        contestService.contact(input);
        return success();
    }

    @PostMapping("/team/preview")
    public AjaxResult preview(@RequestBody ContestConfirm input) {
        return success((Object)teams.invitedTeam(input.invite));
    }

    @GetMapping("/team")
    public AjaxResult team() { return success(teams.mine()); }

    @PostMapping("/team/{action}")
    public AjaxResult change(@PathVariable String action, @RequestBody ContestConfirm input) {
        contestService.changeTeam(action,input);
        return success();
    }

    // ---- 参赛确认 ----
    @GetMapping("/confirm")
    public AjaxResult myConfirm() {
        return success(contestService.myConfirm(SecurityUtils.getUserId()));
    }

    @PostMapping("/confirm")
    public AjaxResult confirm(@RequestBody ContestConfirm form) {
        return success(contestService.confirm(form));
    }

    @PostMapping("/quit")
    public AjaxResult quit() {
        contestService.quit();
        return success();
    }

    // ---- 我的作品 ----
    @Autowired private com.ruoyi.contest.review.ReviewPlanService plans;

    @PostMapping("/supplement/{id}")
    public AjaxResult supplement(@PathVariable Long id,@RequestBody Map<String,String> body) {
        projectService.supplement(id,body.get("url"));
        return success();
    }

    @GetMapping("/submission")
    public AjaxResult submission() {
        var data = contestService.submissionWindow();
        ContestConfirm me = contestService.myConfirm(SecurityUtils.getUserId());
        if (me != null && "0".equals(me.confirmStatus)) {
            var rules = teams.rules();
            boolean leader = me.userId.equals(me.leaderId);
            boolean ready = teams.isReady(me.teamId);
            data.put("teamName", me.teamName);
            data.put("ready", ready);
            data.put("leader", leader);
            data.put("canEdit", ready && "open".equals(data.get("phase")) && (leader || rules.edit()==1));
            data.put("workMax", rules.works());
            if (contestService.stageActive("review")) data.put("requests",plans.requests(me.teamId));
            data.put("recent", teams.recent(me.teamId));
        }
        return success(data);
    }

    @GetMapping("/my-works")
    public TableDataInfo myWorks(Project query) {
        query.userId = null;
        query.teamId = contestService.requireConfirmed(SecurityUtils.getUserId()).teamId;
        startPage();
        return getDataTable(projectService.list(query));
    }

    @GetMapping("/project/{id}")
    public AjaxResult myProject(@PathVariable Long id) {
        Project p = projectService.requireOwned(id);
        Map<String, Object> data = new HashMap<>();
        data.put("project", p);
        data.put("materials", projectService.materials(id));
        data.put("logs", projectService.logs(id));
        return success(data);
    }

    @GetMapping("/project/checkName")
    public AjaxResult checkName(@RequestParam String name, @RequestParam(required = false) Long excludeId) {
        return success(projectService.checkName(name, excludeId));
    }

    @PostMapping("/project")
    public AjaxResult create(@RequestBody Project project) {
        return success(projectService.create(project));
    }

    @PutMapping("/project")
    public AjaxResult update(@RequestBody Project project) {
        projectService.update(project);
        return success();
    }

    @PostMapping("/project/submit/{id}")
    public AjaxResult submit(@PathVariable Long id) {
        projectService.submit(id);
        return success();
    }

    @PostMapping("/project/withdraw/{id}")
    public AjaxResult withdraw(@PathVariable Long id) {
        projectService.withdraw(id);
        return success();
    }

    @DeleteMapping("/project/{id}")
    public AjaxResult delete(@PathVariable Long id) {
        projectService.delete(id);
        return success();
    }

    // ---- 过程材料 ----
    @GetMapping("/materials/{projectId}")
    public AjaxResult materials(@PathVariable Long projectId) {
        projectService.requireOwned(projectId);
        return success(projectService.materials(projectId));
    }

    @PostMapping("/material")
    public AjaxResult addMaterial(@RequestBody ProjectMaterial material) {
        projectService.addMaterial(material);
        return success();
    }

    @DeleteMapping("/material/{id}")
    public AjaxResult removeMaterial(@PathVariable Long id) {
        projectService.removeMaterial(id);
        return success();
    }

    // ---- 收藏 ----
    @PostMapping("/favorite/{projectId}")
    public AjaxResult toggleFavorite(@PathVariable Long projectId) {
        return success(favoriteService.toggle(SecurityUtils.getUserId(), projectId));
    }

    @GetMapping("/favorites")
    public AjaxResult favorites() {
        return success(favoriteService.mine(SecurityUtils.getUserId()));
    }

    // ---- 投票 ----
    @PostMapping("/vote/{projectId}")
    public AjaxResult vote(@PathVariable Long projectId, HttpServletRequest request) {
        String deviceId = request.getHeader("X-Device-Id");
        return success(voteService.vote(SecurityUtils.getUserId(), projectId, IpUtils.getIpAddr(request), deviceId));
    }

    @PostMapping("/vote/revoke/{projectId}")
    public AjaxResult revoke(@PathVariable Long projectId) {
        voteService.revoke(SecurityUtils.getUserId(), projectId);
        return success();
    }

    @GetMapping("/vote/myStatus")
    public AjaxResult voteStatus() {
        return success(voteService.myStatus(SecurityUtils.getUserId()));
    }

    // ---- 播客收藏 ----
    @PostMapping("/podcast/favorite/{podcastId}")
    public AjaxResult podcastFavorite(@PathVariable Long podcastId) {
        return success(podcastService.toggleFavorite(SecurityUtils.getUserId(), podcastId));
    }

    // ---- 个人信息聚合 ----
    @GetMapping("/my-info")
    public AjaxResult myInfo() {
        Long uid = SecurityUtils.getUserId();
        Map<String, Object> data = new HashMap<>();
        data.put("confirm", contestService.myConfirm(uid));
        data.put("voteStatus", voteService.myStatus(uid));
        Project q = new Project();
        q.userId = uid;
        data.put("works", projectService.list(q));
        data.put("favorites", favoriteService.mine(uid));
        return success(data);
    }
}