package com.ruoyi.contest.controller.admin;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.service.ProjectService;

/** 作品管理（管理端） */
@RestController
@RequestMapping("/contest/project")
public class ProjectAdminController extends BaseController {

    @Autowired
    private ProjectService projectService;

    @PreAuthorize("@ss.hasPermi('contest:project:list')")
    @GetMapping("/list")
    public TableDataInfo list(Project query) {
        startPage();
        return getDataTable(projectService.list(query));
    }

    @PreAuthorize("@ss.hasPermi('contest:project:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        Map<String, Object> data = new HashMap<>();
        data.put("project", projectService.detail(id, getUserId()));
        data.put("materials", projectService.materials(id));
        data.put("logs", projectService.logs(id));
        return success(data);
    }

    @PreAuthorize("@ss.hasPermi('contest:project:edit')")
    @Log(title = "作品管理", businessType = BusinessType.UPDATE)
    @PutMapping("/shelf")
    public AjaxResult shelf(@RequestBody Project body) {
        projectService.shelf(body.projectId, body.shelfStatus);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:project:edit')")
    @Log(title = "作品管理", businessType = BusinessType.UPDATE)
    @PutMapping("/return")
    public AjaxResult returnForModification(@RequestBody Project body) {
        projectService.returnForModification(body.projectId, body.returnReason);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:project:edit')")
    @Log(title = "作品管理", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public AjaxResult changeStatus(@RequestBody Project body) {
        projectService.changeStatus(body.projectId, body.status);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:project:edit')")
    @Log(title = "作品管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Project project) {
        projectService.update(project);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:project:sync')")
    @Log(title = "评审同步", businessType = BusinessType.UPDATE)
    @PostMapping("/sync/{id}")
    public AjaxResult sync(@PathVariable Long id) {
        return success(projectService.syncToReview(id));
    }

    @PreAuthorize("@ss.hasPermi('contest:project:remove')")
    @Log(title = "作品管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        for (Long id : ids) projectService.delete(id);
        return success();
    }
}