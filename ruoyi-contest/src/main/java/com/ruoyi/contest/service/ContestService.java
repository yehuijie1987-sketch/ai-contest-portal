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
    @Autowired private TeamService teams;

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
        info.put("worksEnabled", worksEnabled());
        return info;
    }

    /** 作品广场及公开作品资源开关，默认开启。 */
    public boolean worksEnabled() {
        String value = config.selectConfigByKey("contest.portal.worksEnabled");
        return !"false".equalsIgnoreCase(value) && !"0".equals(value);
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

    public void requireSubmissionPeriod() {
        if (!stageActive("submit")) throw new ServiceException("当前不在投稿时段，请查看赛程");
    }

    public Map<String,Object> submissionWindow() {
        Map<String,Object> result = new HashMap<>();
        result.put("phase", "closed");
        Date now = new Date();
        for (ContestStage s : activeStages()) {
            if (!"submit".equals(s.stageCode) || s.startTime == null || s.endTime == null) continue;
            result.put("start", s.startTime);
            result.put("end", s.endTime);
            result.put("phase", now.before(s.startTime) ? "upcoming" : now.after(s.endTime) ? "ended" : "open");
            break;
        }
        return result;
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

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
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
        if (exist != null) throw new ServiceException("该账号已有报名或退赛记录");
        if (!SecurityUtils.getLoginUser().getUser().getRoles().stream().anyMatch(r->"team".equals(r.getRoleKey()))) throw new ServiceException("请使用学生账号报名");
        if (!registration.invitation(getSchoolId(),getContestId()) && (form.invite==null || form.invite.isBlank()))
            throw new ServiceException("请使用队长统一报名表");
        form.userId = userId;
        form.source = "self";
        form.teamId = form.invite == null || form.invite.isBlank() ? teams.create(form.teamName,userId) : teams.accept(form);
        try {
            confirmMapper.insert(form);
        } catch (DuplicateKeyException e) {
            throw new ServiceException("账号或学号已报名，请刷新后查看");
        }
        return confirmMapper.selectByUserId(userId);
    }

    @Transactional
    public void contact(ContestConfirm form) {
        ContestConfirm current=requireConfirmed(SecurityUtils.getUserId());
        if (!"self".equals(current.source) || !Boolean.TRUE.equals(registrationInfo().get("open")))
            throw new ServiceException("当前无法自行变更报名资料");
        if (registration.sameCollege(getSchoolId(),getContestId()) && !java.util.Objects.equals(current.college,form.college))
            throw new ServiceException("限同学院参赛，请由队长统一修改学院");
        teams.lock(current.teamId);
        teams.bump(current.teamId);
        current.phone=form.phone;
        current.college=form.college;
        validateEntry(current);
        if (confirmMapper.updateContact(current)!=1) throw new ServiceException("队伍已变更，请刷新");
    }

    public void changeTeam(String action, ContestConfirm input) {
        ContestConfirm c=requireConfirmed(SecurityUtils.getUserId());
        if (!Boolean.TRUE.equals(registrationInfo().get("open"))) throw new ServiceException("当前未开放自主报名，请联系管理员");
        if (!registration.invitation(getSchoolId(),getContestId()) && !List.of("cancel","transfer","quit").contains(action))
            throw new ServiceException("请使用队长统一报名表修改队伍");
        teams.change(c.teamId,action,input,false);
    }

    public void quit() {
        changeTeam("quit",new ContestConfirm());
    }

    /** 投稿前置校验：必须已确认参赛 */
    public ContestConfirm requireConfirmed(Long userId) {
        ContestConfirm c = confirmMapper.selectByUserId(userId);
        if (c == null || !"0".equals(c.confirmStatus)) throw new ServiceException("请先在「赛事报名」页确认参赛");
        return c;
    }
}