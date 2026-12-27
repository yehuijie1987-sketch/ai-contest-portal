package com.ruoyi.contest.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.contest.domain.AwardResult;
import com.ruoyi.contest.domain.AwardsConfig;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.AwardResultMapper;
import com.ruoyi.contest.mapper.AwardsConfigMapper;
import com.ruoyi.contest.service.ContestService;
import com.ruoyi.contest.service.FormConfigService;
import com.ruoyi.contest.service.PodcastService;
import com.ruoyi.contest.service.ProjectService;
import com.ruoyi.contest.service.VoteService;
import com.ruoyi.system.domain.SysNotice;
import com.ruoyi.system.service.ISysNoticeService;

/** 门户公开接口（无需登录） */
@Anonymous
@RestController
@RequestMapping("/portal")
public class PortalPublicController extends BaseController {

    @Autowired private com.ruoyi.contest.service.RosterService roster;
    @PostMapping("/activate")
    public AjaxResult activate(@RequestBody Map<String,String> input) {
        roster.activate(input.get("key"),input.get("password"));
        return success();
    }

    @Autowired
    private ContestService contestService;
    @Autowired
    private ProjectService projectService;
    @Autowired
    private VoteService voteService;
    @Autowired
    private FormConfigService formConfigService;
    @Autowired
    private PodcastService podcastService;
    @Autowired
    private AwardsConfigMapper awardsConfigMapper;
    @Autowired
    private AwardResultMapper awardResultMapper;
    @Autowired
    private ISysNoticeService noticeService;

    /** 首页聚合：赛程+当前阶段+统计 */
    @GetMapping("/home")
    public AjaxResult home() {
        Map<String, Object> data = contestService.home();
        SysNotice q = new SysNotice();
        q.setStatus("0");
        List<SysNotice> notices = noticeService.selectNoticeList(q);
        data.put("notices", notices.size() > 5 ? notices.subList(0, 5) : notices);
        data.put("ranking", voteService.ranking(10));
        data.put("worksEnabled", contestService.worksEnabled());
        return success(data);
    }

    @GetMapping("/registration")
    public AjaxResult registration() {
        return success(contestService.registrationInfo());
    }

    @GetMapping("/stages")
    public AjaxResult stages() {
        return success(contestService.publicStages());
    }

    @GetMapping("/notices")
    public TableDataInfo notices(SysNotice query) {
        query.setStatus("0");
        startPage();
        return getDataTable(noticeService.selectNoticeList(query));
    }

    /** 作品广场（分页） */
    @GetMapping("/works")
    public TableDataInfo works(Project query) {
        if (!contestService.worksEnabled()) throw new com.ruoyi.common.exception.ServiceException("作品广场未开放");
        startPage();
        return getDataTable(projectService.plaza(query));
    }

    @GetMapping("/works/{id}")
    public AjaxResult workDetail(@PathVariable Long id) {
        if (!contestService.worksEnabled()) return AjaxResult.error(404, "作品广场未开放");
        try {
            return success(projectService.detail(id, null));
        } catch (com.ruoyi.common.exception.ServiceException e) {
            return AjaxResult.error(404, "作品不存在或已删除");
        }
    }

    @GetMapping("/works/s/{code}")
    public AjaxResult workByCode(@PathVariable String code) {
        if (!contestService.worksEnabled()) return AjaxResult.error(404, "作品广场未开放");
        try {
            return success(projectService.byShareCode(code, null));
        } catch (com.ruoyi.common.exception.ServiceException e) {
            return AjaxResult.error(404, "分享码无效或作品已删除");
        }
    }

    /** 投票排行榜 */
    @GetMapping("/ranking")
    public AjaxResult ranking(@RequestParam(defaultValue = "50") int topN) {
        return success(voteService.ranking(Math.min(topN, 200)));
    }

    /** 投稿动态表单 schema */
    @GetMapping("/form/schema")
    public AjaxResult formSchema(@RequestParam(defaultValue = "A") String track) {
        return success(formConfigService.schema(track));
    }

    @GetMapping("/podcast")
    public AjaxResult podcastList() {
        return success(podcastService.publishedList());
    }

    @GetMapping("/podcast/{id}")
    public AjaxResult podcastDetail(@PathVariable Long id) {
        return success(podcastService.detail(id));
    }

    @PostMapping("/podcast/play/{id}")
    public AjaxResult podcastPlay(@PathVariable Long id) {
        podcastService.play(id);
        return success();
    }

    /** 奖项设置 */
    @GetMapping("/awards")
    public AjaxResult awards() {
        AwardsConfig q = new AwardsConfig();
        q.status = "0";
        return success(awardsConfigMapper.selectList(q));
    }

    /** 公示：获奖结果（公示中） */
    @GetMapping("/publicity")
    public AjaxResult publicity() {
        AwardResult q = new AwardResult();
        q.publicityStatus = "1";
        Map<String, Object> data = new HashMap<>();
        data.put("results", awardResultMapper.selectList(q));
        data.put("awards", awardsConfigMapper.selectList(new AwardsConfig()));
        return success(data);
    }
}