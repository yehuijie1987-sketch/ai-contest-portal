package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.contest.domain.AwardResult;
import com.ruoyi.contest.mapper.AwardResultMapper;

/** 获奖结果与公示 */
@RestController
@RequestMapping("/contest/result")
public class AwardResultController extends BaseController {

    @Autowired
    private AwardResultMapper mapper;

    @PreAuthorize("@ss.hasPermi('contest:result:list')")
    @GetMapping("/list")
    public TableDataInfo list(AwardResult query) {
        startPage();
        return getDataTable(mapper.selectList(query));
    }

    @PreAuthorize("@ss.hasPermi('contest:result:add')")
    @Log(title = "获奖结果", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult save(@RequestBody AwardResult result) {
        if (result.publicityStatus == null) result.publicityStatus = "0";
        return toAjax(mapper.upsert(result));
    }

    @PreAuthorize("@ss.hasPermi('contest:result:edit')")
    @Log(title = "获奖公示", businessType = BusinessType.UPDATE)
    @PutMapping("/publicity")
    public AjaxResult publicity(@RequestBody AwardResult result) {
        return toAjax(mapper.updatePublicity(result));
    }

    @PreAuthorize("@ss.hasPermi('contest:result:remove')")
    @Log(title = "获奖结果", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        int n = 0;
        for (Long id : ids) n += mapper.deleteById(id);
        return toAjax(n);
    }
}