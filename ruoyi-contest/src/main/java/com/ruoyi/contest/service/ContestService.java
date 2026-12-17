package com.ruoyi.contest.service;

import java.util.Date;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import com.ruoyi.contest.mapper.RegistrationMapper;
import com.ruoyi.system.service.ISysConfigService;
import static com.ruoyi.contest.tenant.SchoolContext.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.domain.ContestStage;
import com.ruoyi.contest.mapper.ContestConfirmMapper;
import com.ruoyi.contest.mapper.ContestStageMapper;
import com.ruoyi.contest.mapper.ProjectMapper;

/** 赛程 + 参赛确认 + 门户首页聚合 */
@Service
public class ContestService {

    @Autowired
    private ContestStageMapper stageMapper;
    @Autowired
    private ContestConfirmMapper confirmMapper;
    @Autowired
    private ProjectMapper projectMapper;
    @Autowired
    private StringRedisTemplate redis;

    @Autowired private RegistrationMapper registration;
    @Autowired private ISysConfigService config;

    public Map<String,Object> registrationInfo() {
        Map<String,Object> info = registration.info(getSchoolId(), getContestId());
        boolean self = !"import".equals(info.get("mode"));
        info.put("open", self && stageActive("register"));
        info.put("canRegister", self && "true".equals(config.selectConfigByKey("sys.account.registerUser")));
        info.put("submitOpen", stageActive("submit"));
        return info;
    }

    private String stageCacheKey() {
        return "contest:" + com.ruoyi.contest.tenant.SchoolContext.getSchoolId() + ":" + com.ruoyi.contest.tenant.SchoolContext.getContestId() + ":stage:active:list";
    }

    /** 赛程列表共享缓存30s，所有实例读取同一内容，写操作主动失效 */
    private List<ContestStage> activeStages() {
        try {
            String cached = redis.opsForValue().get(stageCacheKey());
            if (cached != null && !cached.isBlank()) return JSON.parseArray(cached, ContestStage.class);
        } catch (Exception ignored) { }
        List<ContestStage> stages = stageMapper.selectActiveList();
        redis.opsForValue().set(stageCacheKey(), JSON.toJSONString(stages), java.time.Duration.ofSeconds(30));
        return stages;
    }

    /** 管理端赛程变更后，所有实例的共享缓存立即失效 */
    public void evictStageCache() { redis.delete(stageCacheKey()); }

    public List<ContestStage> publicStages() {
        return activeStages();
    }

    /** 当前所处阶段：取时间命中的最后一个；无命中返回 null */
    public ContestStage currentStage() {
        Date now = new Date();
        ContestStage current = null;
        for (ContestStage s : activeStages()) {
            if (s.startTime != null && s.endTime != null && !now.before(s.startTime) && !now.after(s.endTime)) {
                current = s;
            }
        }
        return current;
    }

    public boolean stageActive(String code) {
        Date now = new Date();
        for (ContestStage s : activeStages()) {
            if (code.equals(s.stageCode) && s.startTime != null && s.endTime != null
                    && !now.before(s.startTime) && !now.after(s.endTime)) {
                return true;
            }
        }
        return false;
    }

    public Map<String, Object> home() {
        Map<String, Object> data = new HashMap<>();
        data.put("stages", activeStages());
        data.put("currentStage", currentStage());
        data.put("stats", projectMapper.selectStats());
        return data;
    }

    // ---- 参赛确认 ----

    public ContestConfirm myConfirm(Long userId) {
        return confirmMapper.selectByUserId(userId);
    }

    static void validateEntry(ContestConfirm form) {
        form.realName = form.realName == null ? "" : form.realName.strip();
        form.studentNo = form.studentNo == null ? "" : form.studentNo.strip();
        if (form.realName.isEmpty() || form.realName.length() > 64) throw new ServiceException("请填写真实姓名（最多64字）");
        if (form.studentNo.isEmpty() || form.studentNo.length() > 32) throw new ServiceException("请填写学号/工号（最多32位）");
        if (form.college != null && form.college.length() > 128) throw new ServiceException("学院最多128字");
        if (form.phone != null && form.phone.length() > 20) throw new ServiceException("手机号最多20位");
    }

    @Transactional
    public ContestConfirm confirm(ContestConfirm form) {
        Long userId = SecurityUtils.getUserId();
        if (!stageActive("register")) throw new ServiceException("当前不在报名确认阶段");
        String mode = registration.mode(getSchoolId(), getContestId());
        if (!"self".equals(mode) && !"both".equals(mode)) throw new ServiceException("本场赛事仅接受名单导入，请联系管理员");
        validateEntry(form);
        // 学号全赛事唯一，防止同一人多账号参赛/刷票
        ContestConfirm sameNo = confirmMapper.selectByStudentNo(form.studentNo);
        if (sameNo != null && !sameNo.userId.equals(userId)) throw new ServiceException("该学号已确认参赛，请勿重复报名");
        ContestConfirm exist = confirmMapper.selectByUserId(userId);
        form.userId = userId;
        if (exist == null) {
            form.source = "self";
            try {
                confirmMapper.insert(form);
            } catch (DuplicateKeyException e) {
                throw new ServiceException("账号或学号已报名，请刷新后查看");
            }
        } else {
            if ("1".equals(exist.confirmStatus)) throw new ServiceException("已退赛，如需重新参赛请联系管理员");
            if ("import".equals(exist.source)) throw new ServiceException("导入名单由管理员维护");
            form.quitTime = null;
            form.confirmStatus = "0";
            form.confirmTime = exist.confirmTime != null ? exist.confirmTime : new Date();
            confirmMapper.update(form);
        }
        return confirmMapper.selectByUserId(userId);
    }

    public void quit() {
        Long userId = SecurityUtils.getUserId();
        ContestConfirm exist = confirmMapper.selectByUserId(userId);
        if (exist == null) throw new ServiceException("尚未确认参赛");
        exist.confirmStatus = "1";
        exist.quitTime = new Date();
        confirmMapper.update(exist);
    }

    /** 投稿前置校验：必须已确认参赛 */
    public ContestConfirm requireConfirmed(Long userId) {
        ContestConfirm c = confirmMapper.selectByUserId(userId);
        if (c == null || !"0".equals(c.confirmStatus)) throw new ServiceException("请先在「赛事报名」页确认参赛");
        return c;
    }
}