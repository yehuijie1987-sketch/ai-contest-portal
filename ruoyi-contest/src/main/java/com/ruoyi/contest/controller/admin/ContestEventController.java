package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.contest.domain.ContestEvent;
import com.ruoyi.contest.mapper.ContestEventMapper;
import com.ruoyi.contest.tenant.ContestEventService;
import com.ruoyi.contest.tenant.SchoolContext;
import com.ruoyi.contest.tenant.SchoolService;

/** 系统管理员维护学校下属赛事及赛事管理员 */
@RestController
@RequestMapping("/contest/event")
public class ContestEventController extends BaseController {
    @Autowired private ContestEventMapper eventMapper;
    @Autowired private ContestEventService eventService;
    @Autowired private SchoolService schoolService;

    @GetMapping("/list")
    public AjaxResult list() {
        schoolService.requireSuperAdmin();
        return success(eventMapper.selectBySchool(SchoolContext.getSchoolId()));
    }

    @PostMapping
    public AjaxResult create(@RequestBody ContestEvent event) { return success(eventService.create(event)); }

    @PostMapping("/{contestId}/admins/{userId}")
    public AjaxResult assign(@PathVariable Long contestId, @PathVariable Long userId) {
        eventService.assignAdmin(SchoolContext.getSchoolId(), contestId, userId);
        return success();
    }

    @DeleteMapping("/{contestId}/admins/{userId}")
    public AjaxResult remove(@PathVariable Long contestId, @PathVariable Long userId) {
        eventService.removeAdmin(contestId, userId);
        return success();
    }

    @GetMapping("/{contestId}/admins")
    public AjaxResult admins(@PathVariable Long contestId) {
        schoolService.requireSuperAdmin();
        return success(eventMapper.selectAdminIds(contestId));
    }

    @DeleteMapping("/{contestId}")
    public AjaxResult delete(@PathVariable Long contestId) {
        eventService.delete(contestId);
        return success();
    }
}
