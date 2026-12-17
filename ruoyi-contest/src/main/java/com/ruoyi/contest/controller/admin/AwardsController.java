package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.contest.domain.AwardsConfig;
import com.ruoyi.contest.mapper.AwardsConfigMapper;

/** 奖项配置 */
@RestController
@RequestMapping("/contest/awards")
public class AwardsController extends BaseController {

    @Autowired
    private AwardsConfigMapper mapper;

    @PreAuthorize("@ss.hasPermi('contest:awards:list')")
    @GetMapping("/list")
    public TableDataInfo list(AwardsConfig query) {
        startPage();
        return getDataTable(mapper.selectList(query));
    }

    @PreAuthorize("@ss.hasPermi('contest:awards:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(mapper.selectById(id));
    }

    @PreAuthorize("@ss.hasPermi('contest:awards:add')")
    @Log(title = "奖项配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AwardsConfig award) {
        return toAjax(mapper.insert(award));
    }

    @PreAuthorize("@ss.hasPermi('contest:awards:edit')")
    @Log(title = "奖项配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AwardsConfig award) {
        return toAjax(mapper.update(award));
    }

    @PreAuthorize("@ss.hasPermi('contest:awards:remove')")
    @Log(title = "奖项配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        int n = 0;
        for (Long id : ids) n += mapper.deleteById(id);
        return toAjax(n);
    }
}