package com.ruoyi.contest.review;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.review.domain.Expert;
import com.ruoyi.contest.review.domain.ExpertGroup;
import com.ruoyi.contest.review.mapper.ExpertGroupMapper;
import com.ruoyi.contest.review.mapper.ExpertMapper;
import com.ruoyi.contest.review.mapper.ReviewScoreMapper;
import com.ruoyi.contest.review.mapper.ScoreRevisionMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISysUserService;

/** 专家档案、评审组与作品分配 */
@Service
public class ReviewAssignmentService {
    private static final SecureRandom RAND = new SecureRandom();

    @Autowired private ReviewPlanService plans;
    @Autowired private ExpertMapper expertMapper;
    @Autowired private ExpertGroupMapper groupMapper;
    @Autowired private ReviewScoreMapper scoreMapper;
    @Autowired private ScoreRevisionMapper revisionMapper;
    @Autowired private ProjectMapper projectMapper;
    @Autowired private ISysUserService userService;
    @Autowired private SysUserMapper userMapper;

    @Transactional
    public Map<String, Object> importExperts(List<Map<String, String>> rows, String initPassword) {
        int created = 0, skipped = 0;
        List<String> errors = new ArrayList<>();
        for (Map<String, String> row : rows) {
            String name = StringUtils.trimToEmpty(row.get("name"));
            if (StringUtils.isEmpty(name)) { skipped++; continue; }
            String category = StringUtils.defaultIfBlank(row.get("category"), "校内");
            String unit = StringUtils.trimToEmpty(row.get("unit"));
            String userName = name;
            SysUser check = new SysUser(); check.setUserName(userName);
            if (!userService.checkUserNameUnique(check)) { skipped++; continue; }
            SysUser u = new SysUser();
            u.setUserName(userName); u.setNickName(name);
            u.setPassword(SecurityUtils.encryptPassword(initPassword));
            u.setStatus("0"); u.setRoleIds(new Long[]{3L}); u.setCreateBy("admin");
            userService.insertUser(u);
            Expert e = new Expert();
            e.userId = u.getUserId(); e.realName = name; e.category = category; e.unit = unit;
            expertMapper.insert(e); created++;
        }
        Map<String, Object> r = new HashMap<>();
        r.put("created", created); r.put("skipped", skipped); r.put("errors", errors);
        return r;
    }

    public void resetExpertPassword(Long expertId, String initPassword) {
        Expert e = expertMapper.selectById(expertId);
        if (e == null) throw new ServiceException("专家不存在");
        userService.resetUserPwd(e.userId, SecurityUtils.encryptPassword(initPassword));
        userMapper.resetPwdUpdateDate(e.userId);
    }

    @Transactional
    public void changeGroup(Long id,Long group) {
        plans.lockEvent();
        Expert e=expertMapper.selectById(id);
        if (e==null || group!=null && groupMapper.selectById(group)==null) throw new ServiceException("专家或评审组不存在");
        if (!scoreMapper.selectByExpert(e.userId).isEmpty()) throw new ServiceException("专家已有评分，不能调组");
        expertMapper.updateGroup(id,group);
    }

    @Transactional
    public void removeExpert(Long expertId) {
        plans.lockEvent();
        Expert e = expertMapper.selectById(expertId);
        if (e == null) return;
        if (!scoreMapper.selectByExpert(e.userId).isEmpty()) throw new ServiceException("专家已有评分，不能删除");
        revisionMapper.deleteByExpert(e.userId);
        expertMapper.deleteById(expertId);
        userService.deleteUserByIds(new Long[]{e.userId});
    }

    @Transactional
    public void removeGroup(Long groupId) {
        ExpertGroup g = groupMapper.selectById(groupId);
        if (g == null) throw new ServiceException("评审组不存在");
        if (expertMapper.countByGroup(groupId) > 0) throw new ServiceException("组内仍有专家，请先移出或移除专家");
        if (projectMapper.countByReviewGroup(groupId) > 0) throw new ServiceException("该组仍有分配作品，请先取消分配");
        groupMapper.deleteById(groupId);
    }

    @Transactional
    public List<ExpertGroup> autoFormGroups(int sizeLimit) {
        if (sizeLimit<1 || sizeLimit>50) throw new ServiceException("分组人数须为1至50");
        List<Expert> ungrouped = expertMapper.selectUngrouped();
        if (ungrouped.isEmpty()) throw new ServiceException("没有未分组的专家");
        List<Expert> inside = ungrouped.stream().filter(e -> "校内".equals(e.category)).collect(Collectors.toList());
        List<Expert> outside = ungrouped.stream().filter(e -> "校外".equals(e.category)).collect(Collectors.toList());
        List<Expert> other = ungrouped.stream().filter(e -> !"校内".equals(e.category) && !"校外".equals(e.category)).collect(Collectors.toList());
        List<Expert> mixed = new ArrayList<>();
        int max = Math.max(inside.size(), outside.size());
        for (int i = 0; i < max; i++) { if (i < inside.size()) mixed.add(inside.get(i)); if (i < outside.size()) mixed.add(outside.get(i)); }
        mixed.addAll(other);
        int numGroups = Math.max(1, mixed.size() / sizeLimit);
        int gnum = groupMapper.count();
        List<ExpertGroup> created = new ArrayList<>();
        int idx = 0;
        for (int g = 0; g < numGroups; g++) {
            int size = (g == numGroups - 1) ? (mixed.size() - idx) : sizeLimit;
            List<Expert> chunk = mixed.subList(idx, idx + size); idx += size; gnum++;
            ExpertGroup grp = new ExpertGroup(); grp.groupName = "第" + gnum + "组";
            groupMapper.insert(grp);
            expertMapper.batchUpdateGroup(chunk.stream().map(e -> e.expertId).collect(Collectors.toList()), grp.groupId);
            grp.memberCount = chunk.size(); created.add(grp);
        }
        return created;
    }

    @Transactional
    public Map<String, Object> autoAssign(boolean reassign) {
        plans.lockEvent();
        var configs=plans.all();
        List<ExpertGroup> groups = groupMapper.selectAll();
        List<Expert> experts = expertMapper.selectAll();
        List<Project> works = projectMapper.selectReviewPool();
        List<ExpertGroup> active = groups.stream().filter(g -> experts.stream().anyMatch(e -> g.groupId.equals(e.groupId))).collect(Collectors.toList());
        if (active.isEmpty()) throw new ServiceException("请先创建小组并添加专家");
        List<Project> targets = works.stream().filter(w -> reassign || w.reviewGroupId == null).collect(Collectors.toList());
        if (reassign && works.stream().anyMatch(w->w.finalScore!=null || !scoreMapper.selectByProject(w.projectId).isEmpty())) throw new ServiceException("已有评分，不能重新分配");
        Map<Long, Integer> loads = new HashMap<>();
        active.forEach(g -> loads.put(g.groupId, 0));
        if (!reassign) works.forEach(w -> { if (w.reviewGroupId != null && loads.containsKey(w.reviewGroupId)) loads.merge(w.reviewGroupId, 1, Integer::sum); });
        Map<Long, Set<String>> groupExperts = new HashMap<>();
        active.forEach(g -> groupExperts.put(g.groupId, experts.stream().filter(e -> g.groupId.equals(e.groupId)).map(e -> e.realName).collect(Collectors.toSet())));
        Map<String, List<Project>> clusters = new LinkedHashMap<>();
        targets.forEach(w -> clusters.computeIfAbsent(StringUtils.defaultIfBlank(w.track, "A"), k -> new ArrayList<>()).add(w));
        List<Project> ordered = new ArrayList<>();
        clusters.keySet().stream().sorted().forEach(k -> {
            List<Project> arr = clusters.get(k);
            for (int i = arr.size() - 1; i > 0; i--) { int j = RAND.nextInt(i + 1); Project t = arr.get(i); arr.set(i, arr.get(j)); arr.set(j, t); }
            ordered.addAll(arr);
        });
        Map<Long, List<Long>> byGroup = new HashMap<>();
        List<String> unassigned = new ArrayList<>();
        for (Project w : ordered) {
            ReviewPlan plan=configs.get(w.track);
            if (plan==null || plan.manual || w.finalScore!=null) { unassigned.add(w.projectName); continue; }
            Set<String> names = plan.avoid ? splitNames(w.teacherName) : Set.of();
            List<ExpertGroup> allowed = active.stream().filter(g -> g.memberCount>=plan.reviewers).filter(g -> groupExperts.get(g.groupId).stream().noneMatch(names::contains)).collect(Collectors.toList());
            if (allowed.isEmpty()) { unassigned.add(w.projectName); continue; }
            java.util.Collections.shuffle(allowed, RAND);
            allowed.sort((a, b) -> Integer.compare(loads.get(a.groupId), loads.get(b.groupId)));
            ExpertGroup g = allowed.get(0);
            loads.merge(g.groupId, 1, Integer::sum);
            byGroup.computeIfAbsent(g.groupId, k -> new ArrayList<>()).add(w.projectId);
        }
        byGroup.forEach((gid, ids) -> projectMapper.batchUpdateReviewGroup(ids, gid));
        int assigned = byGroup.values().stream().mapToInt(List::size).sum();
        Map<String, Object> r = new HashMap<>();
        r.put("assigned", assigned); r.put("unassigned", unassigned); r.put("loads", loads);
        return r;
    }

    @Transactional
    public void assign(Long id,Long group) {
        plans.lockEvent();
        Project w=projectMapper.selectById(id);
        if (w==null || !List.of("submitted","reviewing").contains(w.status) || w.finalScore!=null || !scoreMapper.selectByProject(id).isEmpty()) throw new ServiceException("该作品不能调整分组");
        ReviewPlan plan=plans.get(w.track);
        var members=expertMapper.selectAll().stream().filter(e->group!=null && group.equals(e.groupId)).toList();
        if (members.size()<plan.reviewers || plan.avoid && members.stream().anyMatch(e->conflict(w,e)))
            throw new ServiceException("评审组人数不足或存在指导教师");
        projectMapper.batchUpdateReviewGroup(List.of(id),group);
    }

    static boolean conflict(Project w,Expert e) { return splitNames(w.teacherName).contains(e.realName); }

    private static Set<String> splitNames(String s) {
        Set<String> set = new HashSet<>();
        if (StringUtils.isNotBlank(s)) for (String n : s.split("[,，、;；/\\s]+")) if (StringUtils.isNotBlank(n)) set.add(n.trim());
        return set;
    }
}
