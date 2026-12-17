package com.ruoyi.contest.tenant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.contest.domain.ContestEvent;
import com.ruoyi.contest.mapper.ContestEventMapper;

/** 赛事解析与赛事管理员授权 */
@Service
public class ContestEventService {
    @Autowired private ContestEventMapper eventMapper;
    @Autowired private SchoolService schoolService;
    @Autowired private StringRedisTemplate redis;

    public ContestEvent requireContest(Long schoolId, Long contestId) {
        ContestEvent event = eventMapper.selectById(contestId);
        if (event == null || !event.schoolId.equals(schoolId) || !"0".equals(event.status))
            throw new ServiceException("赛事不存在、已停用或不属于当前学校");
        return event;
    }

    public ContestEvent requireContestCode(Long schoolId, String code) {
        ContestEvent event = eventMapper.selectByCode(schoolId, code);
        if (event == null || !"0".equals(event.status)) throw new ServiceException("赛事不存在或已停用");
        return event;
    }

    public ContestEvent create(ContestEvent event) {
        schoolService.requireSuperAdmin();
        schoolService.requireSchool(event.schoolId);
        if (StringUtils.isBlank(event.contestCode) || StringUtils.isBlank(event.contestName))
            throw new ServiceException("赛事编码和名称不能为空");
        if (!event.contestCode.matches("[a-z][a-z0-9-]{1,31}")) throw new ServiceException("赛事编码格式不正确");
        if (eventMapper.selectByCode(event.schoolId, event.contestCode) != null) throw new ServiceException("该学校下赛事编码已存在");
        event.status = "0";
        eventMapper.insert(event);
        redis.opsForValue().set("contest:" + event.schoolId + ":" + event.contestId + ":vote:initialized", "1");
        return event;
    }

    public void assignAdmin(Long schoolId, Long contestId, Long userId) {
        schoolService.requireSuperAdmin();
        requireContest(schoolId, contestId);
        eventMapper.insertAdmin(contestId, userId);
    }

    public void removeAdmin(Long contestId, Long userId) {
        schoolService.requireSuperAdmin();
        eventMapper.deleteAdmin(contestId, userId);
    }

    public void delete(Long contestId) {
        schoolService.requireSuperAdmin();
        if (contestId == 1L) throw new ServiceException("默认赛事不可删除");
        if (eventMapper.countRelations(contestId) > 0) throw new ServiceException("赛事内仍有业务数据，不能删除");
        eventMapper.deleteAdminsByContest(contestId);
        eventMapper.deleteById(contestId);
    }
}
