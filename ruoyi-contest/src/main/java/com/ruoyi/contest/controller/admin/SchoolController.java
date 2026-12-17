package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.contest.domain.School;
import com.ruoyi.contest.mapper.SchoolMapper;
import com.ruoyi.contest.tenant.SchoolService;

/** 系统管理员维护学校及学校管理员 */
@RestController
@RequestMapping("/contest/school")
public class SchoolController extends BaseController {
    @Autowired private SchoolMapper schoolMapper;
    @Autowired private SchoolService schoolService;

    @GetMapping("/list")
    public AjaxResult list() {
        schoolService.requireSuperAdmin();
        return success(schoolMapper.selectAll());
    }

    @PostMapping
    public AjaxResult create(@RequestBody School school) { return success(schoolService.create(school)); }

    @PostMapping("/{schoolId}/admins/{userId}")
    public AjaxResult assign(@PathVariable Long schoolId, @PathVariable Long userId) {
        schoolService.assignAdmin(schoolId, userId);
        return success();
    }

    @DeleteMapping("/{schoolId}/admins/{userId}")
    public AjaxResult remove(@PathVariable Long schoolId, @PathVariable Long userId) {
        schoolService.removeAdmin(schoolId, userId);
        return success();
    }

    @GetMapping("/{schoolId}/admins")
    public AjaxResult admins(@PathVariable Long schoolId) {
        schoolService.requireSuperAdmin();
        return success(schoolMapper.selectAdminIds(schoolId));
    }

    @DeleteMapping("/{schoolId}")
    public AjaxResult delete(@PathVariable Long schoolId) {
        schoolService.delete(schoolId);
        return success();
    }
}
