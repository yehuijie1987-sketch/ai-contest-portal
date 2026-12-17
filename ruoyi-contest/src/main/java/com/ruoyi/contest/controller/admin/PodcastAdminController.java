package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.contest.domain.PodcastMaterial;
import com.ruoyi.contest.service.PodcastService;

/** 播客管理 */
@RestController
@RequestMapping("/contest/podcast")
public class PodcastAdminController extends BaseController {

    @Autowired
    private PodcastService podcastService;

    @PreAuthorize("@ss.hasPermi('contest:podcast:list')")
    @GetMapping("/list")
    public TableDataInfo list(PodcastMaterial query) {
        startPage();
        return getDataTable(podcastService.list(query));
    }

    @PreAuthorize("@ss.hasPermi('contest:podcast:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(podcastService.detail(id));
    }

    @PreAuthorize("@ss.hasPermi('contest:podcast:add')")
    @Log(title = "播客管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody PodcastMaterial podcast) {
        return toAjax(podcastService.add(podcast));
    }

    @PreAuthorize("@ss.hasPermi('contest:podcast:edit')")
    @Log(title = "播客管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody PodcastMaterial podcast) {
        return toAjax(podcastService.edit(podcast));
    }

    @PreAuthorize("@ss.hasPermi('contest:podcast:remove')")
    @Log(title = "播客管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        int n = 0;
        for (Long id : ids) n += podcastService.remove(id);
        return toAjax(n);
    }
}