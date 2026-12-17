package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestStage;
import com.ruoyi.contest.mapper.ContestStageMapper;
import com.ruoyi.contest.service.ContestService;

/** 赛程管理 */
@RestController
@RequestMapping("/contest/stage")
public class ContestStageController extends BaseController {

    @Autowired
    private ContestStageMapper mapper;
    @Autowired
    private ContestService contestService;

    @PreAuthorize("@ss.hasPermi('contest:stage:list')")
    @GetMapping("/list")
    public TableDataInfo list() {
        startPage();
        return getDataTable(mapper.selectAll());
    }

    @PreAuthorize("@ss.hasPermi('contest:stage:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(mapper.selectById(id));
    }

    @PreAuthorize("@ss.hasPermi('contest:stage:add')")
    @Log(title = "赛程管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody ContestStage stage) {
        stage.createBy = SecurityUtils.getUsername();
        int n = mapper.insert(stage);
        contestService.evictStageCache();
        return toAjax(n);
    }

    @PreAuthorize("@ss.hasPermi('contest:stage:edit')")
    @Log(title = "赛程管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody ContestStage stage) {
        stage.updateBy = SecurityUtils.getUsername();
        int n = mapper.update(stage);
        contestService.evictStageCache();
        return toAjax(n);
    }

    @PreAuthorize("@ss.hasPermi('contest:stage:remove')")
    @Log(title = "赛程管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        int n = 0;
        for (Long id : ids) n += mapper.deleteById(id);
        contestService.evictStageCache();
        return toAjax(n);
    }
}