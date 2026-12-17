package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.contest.domain.FormField;
import com.ruoyi.contest.domain.FormOption;
import com.ruoyi.contest.service.FormConfigService;

/** 动态表单配置 */
@RestController
@RequestMapping("/contest/form")
public class FormConfigController extends BaseController {

    @Autowired
    private FormConfigService service;

    @PreAuthorize("@ss.hasPermi('contest:form:list')")
    @GetMapping("/field/list")
    public TableDataInfo fieldList(FormField query) {
        startPage();
        return getDataTable(service.fieldList(query));
    }

    @PreAuthorize("@ss.hasPermi('contest:form:list')")
    @GetMapping("/field/{id}")
    public AjaxResult field(@PathVariable Long id) {
        return success(service.field(id));
    }

    @PreAuthorize("@ss.hasPermi('contest:form:add')")
    @Log(title = "表单字段", businessType = BusinessType.INSERT)
    @PostMapping("/field")
    public AjaxResult addField(@RequestBody FormField field) {
        return toAjax(service.addField(field));
    }

    @PreAuthorize("@ss.hasPermi('contest:form:edit')")
    @Log(title = "表单字段", businessType = BusinessType.UPDATE)
    @PutMapping("/field")
    public AjaxResult editField(@RequestBody FormField field) {
        return toAjax(service.editField(field));
    }

    @PreAuthorize("@ss.hasPermi('contest:form:remove')")
    @Log(title = "表单字段", businessType = BusinessType.DELETE)
    @DeleteMapping("/field/{ids}")
    public AjaxResult removeField(@PathVariable Long[] ids) {
        int n = 0;
        for (Long id : ids) n += service.removeField(id);
        return toAjax(n);
    }

    @PreAuthorize("@ss.hasPermi('contest:form:list')")
    @GetMapping("/option/byField/{fieldId}")
    public AjaxResult options(@PathVariable Long fieldId) {
        return success(service.options(fieldId));
    }

    @PreAuthorize("@ss.hasPermi('contest:form:edit')")
    @Log(title = "表单选项", businessType = BusinessType.INSERT)
    @PostMapping("/option")
    public AjaxResult addOption(@RequestBody FormOption option) {
        return toAjax(service.addOption(option));
    }

    @PreAuthorize("@ss.hasPermi('contest:form:edit')")
    @Log(title = "表单选项", businessType = BusinessType.UPDATE)
    @PutMapping("/option")
    public AjaxResult editOption(@RequestBody FormOption option) {
        return toAjax(service.editOption(option));
    }

    @PreAuthorize("@ss.hasPermi('contest:form:remove')")
    @Log(title = "表单选项", businessType = BusinessType.DELETE)
    @DeleteMapping("/option/{ids}")
    public AjaxResult removeOption(@PathVariable Long[] ids) {
        int n = 0;
        for (Long id : ids) n += service.removeOption(id);
        return toAjax(n);
    }

    /** 全量 schema（字段+选项） */
    @PreAuthorize("@ss.hasPermi('contest:form:list')")
    @GetMapping("/schema/all")
    public AjaxResult schemaAll() {
        return success(service.schema(null));
    }
}