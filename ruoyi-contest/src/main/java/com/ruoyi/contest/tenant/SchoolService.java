package com.ruoyi.contest.tenant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.contest.domain.School;
import com.ruoyi.contest.mapper.SchoolMapper;
import com.ruoyi.contest.mapper.ContestEventMapper;

/** 学校解析与学校管理员授权校验 */
@Service
public class SchoolService {
    @Autowired private SchoolMapper schoolMapper;
    @Autowired private ContestEventMapper contestEventMapper;

    public School requireSchool(Long schoolId) {
        School school = schoolMapper.selectById(schoolId);
        if (school == null || !"0".equals(school.status)) throw new ServiceException("学校不存在或已停用");
        return school;
    }

    public School requireSchoolCode(String code) {
        School school = schoolMapper.selectByCode(code);
        if (school == null || !"0".equals(school.status)) throw new ServiceException("学校不存在或已停用");
        return school;
    }

    public void requireSuperAdmin() {
        if (!SecurityUtils.getLoginUser().getUser().isAdmin()) throw new ServiceException("仅系统管理员可管理学校");
    }

    public void requireCurrentAdmin() {
        if (SecurityUtils.getLoginUser().getUser().isAdmin()) return;
        Long uid = SecurityUtils.getUserId();
        boolean schoolAdmin = schoolMapper.countAdmin(SchoolContext.getSchoolId(), uid) > 0;
        boolean contestAdmin = contestEventMapper.countAdmin(SchoolContext.getContestId(), uid) > 0;
        if (!schoolAdmin && !contestAdmin) throw new ServiceException("您没有当前学校或赛事的管理权限");
    }

    public School create(School school) {
        requireSuperAdmin();
        if (school == null || StringUtils.isBlank(school.schoolCode) || StringUtils.isBlank(school.schoolName))
            throw new ServiceException("学校编码和名称不能为空");
        if (!school.schoolCode.matches("[a-z][a-z0-9-]{1,31}")) throw new ServiceException("学校编码须为小写字母开头的2-32位字母数字或短横线");
        if (schoolMapper.selectByCode(school.schoolCode) != null) throw new ServiceException("学校编码已存在");
        school.status = "0";
        schoolMapper.insert(school);
        return school;
    }

    public void assignAdmin(Long schoolId, Long userId) {
        requireSuperAdmin();
        requireSchool(schoolId);
        schoolMapper.insertAdmin(schoolId, userId);
    }

    public void removeAdmin(Long schoolId, Long userId) {
        requireSuperAdmin();
        schoolMapper.deleteAdmin(schoolId, userId);
    }

    public void delete(Long schoolId) {
        requireSuperAdmin();
        if (schoolId == 1L) throw new ServiceException("默认学校不可删除");
        if (schoolMapper.countRelations(schoolId) > 0) throw new ServiceException("学校内仍有业务数据或赛事，不能删除");
        schoolMapper.deleteAdminsBySchool(schoolId);
        schoolMapper.deleteById(schoolId);
    }
}
