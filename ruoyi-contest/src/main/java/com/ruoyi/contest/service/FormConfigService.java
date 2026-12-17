package com.ruoyi.contest.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.domain.FormField;
import com.ruoyi.contest.domain.FormOption;
import com.ruoyi.contest.mapper.FormConfigMapper;

/** 动态表单：schema 下发 + 投稿数据校验 */
@Service
public class FormConfigService {

    @Autowired
    private FormConfigMapper mapper;

    /** 按赛道下发启用字段+选项 */
    public List<FormField> schema(String track) {
        FormField q = new FormField();
        q.status = "0";
        q.track = track;
        List<FormField> fields = mapper.selectFields(q);
        Map<Long, List<FormOption>> grouped = new java.util.HashMap<>();
        for (FormOption o : mapper.selectAllOptions()) {
            grouped.computeIfAbsent(o.fieldId, k -> new ArrayList<>()).add(o);
        }
        for (FormField f : fields) {
            f.options = grouped.getOrDefault(f.fieldId, new ArrayList<>());
        }
        return fields;
    }

    /** 校验投稿表单数据：必填项、选项合法性 */
    public void validate(String track, String formDataJson) {
        JSONObject data;
        try {
            data = formDataJson == null || formDataJson.isBlank() ? new JSONObject() : JSON.parseObject(formDataJson);
        } catch (Exception e) {
            throw new ServiceException("表单数据格式错误");
        }
        for (FormField f : schema(track)) {
            Object v = data.get(f.fieldKey);
            boolean empty = v == null || (v instanceof String s && s.isBlank())
                    || (v instanceof List<?> l && l.isEmpty());
            if ("1".equals(f.required) && empty) {
                throw new ServiceException("请填写「" + f.fieldLabel + "」");
            }
            if (!empty && ("select".equals(f.fieldType) || "radio".equals(f.fieldType))) {
                boolean ok = f.options.stream().anyMatch(o -> o.optionValue.equals(String.valueOf(v)));
                if (!ok) throw new ServiceException("「" + f.fieldLabel + "」选项不合法");
            }
            if (!empty && "checkbox".equals(f.fieldType) && v instanceof List<?> list) {
                for (Object item : list) {
                    boolean ok = f.options.stream().anyMatch(o -> o.optionValue.equals(String.valueOf(item)));
                    if (!ok) throw new ServiceException("「" + f.fieldLabel + "」选项不合法");
                }
            }
            if (!empty && "url".equals(f.fieldType)) {
                String u = String.valueOf(v).trim().toLowerCase();
                if (!u.startsWith("http://") && !u.startsWith("https://")) {
                    throw new ServiceException("「" + f.fieldLabel + "」仅支持 http/https 链接");
                }
            }
            if (!empty && f.maxLength != null && v instanceof String s && s.length() > f.maxLength) {
                throw new ServiceException("「" + f.fieldLabel + "」不能超过 " + f.maxLength + " 字");
            }
        }
    }

    // ---- 管理端 CRUD ----
    public List<FormField> fieldList(FormField q) { return mapper.selectFields(q); }
    public FormField field(Long id) {
        FormField f = mapper.selectFieldById(id);
        if (f != null) f.options = mapper.selectOptions(id);
        return f;
    }
    public int addField(FormField f) { return mapper.insertField(f); }
    public int editField(FormField f) { return mapper.updateField(f); }
    public int removeField(Long id) {
        mapper.deleteOptionsByField(id);
        return mapper.deleteField(id);
    }
    public List<FormOption> options(Long fieldId) { return mapper.selectOptions(fieldId); }
    public int addOption(FormOption o) { return mapper.insertOption(o); }
    public int editOption(FormOption o) { return mapper.updateOption(o); }
    public int removeOption(Long id) { return mapper.deleteOption(id); }
}