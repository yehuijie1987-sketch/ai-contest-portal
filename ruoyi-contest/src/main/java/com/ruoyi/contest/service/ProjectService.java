package com.ruoyi.contest.service;

import java.security.SecureRandom;
import java.util.Date;
import java.util.List;
import com.alibaba.fastjson2.JSON;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.domain.ProjectLog;
import com.ruoyi.contest.domain.ProjectMaterial;
import com.ruoyi.contest.mapper.FavoriteMapper;
import com.ruoyi.contest.mapper.ProjectLogMapper;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.mapper.ProjectMaterialMapper;
import com.ruoyi.contest.review.mapper.ReviewScoreMapper;
import com.ruoyi.contest.review.mapper.ScoreRevisionMapper;
import com.ruoyi.contest.review.domain.ScoreRevision;

/** 作品全生命周期：草稿→投稿→评审→公示 */
@Service
public class ProjectService {
    @Autowired private TeamService teams;
    @Autowired private com.ruoyi.contest.review.ReviewPlanService plans;

    private static final String CODE_CHARS = "abcdefghjkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private ProjectMapper projectMapper;
    @Autowired
    private ProjectMaterialMapper materialMapper;
    @Autowired
    private ProjectLogMapper logMapper;
    @Autowired
    private FavoriteMapper favoriteMapper;
    @Autowired
    private ContestService contestService;
    @Autowired
    private FormConfigService formConfigService;
    @Autowired
    private ReviewSyncService reviewSyncService;
    @Autowired
    private VoteService voteService;
    @Autowired
    private ReviewScoreMapper reviewScoreMapper;
    @Autowired
    private ScoreRevisionMapper scoreRevisionMapper;

    public List<Project> list(Project query) { return projectMapper.selectList(query); }

    public List<Project> plaza(Project query) {
        query.plazaFlag = true;
        return projectMapper.selectList(query);
    }

    public Project detail(Long id, Long viewerId) {
        Project p = projectMapper.selectById(id);
        if (p == null) throw new ServiceException("作品不存在");
        if (viewerId == null && (!List.of("submitted","reviewing","shortlisted","awarded").contains(p.status) || !"1".equals(p.shelfStatus)))
            throw new ServiceException("作品未公开");
        projectMapper.incrView(id);
        if (viewerId != null) p.favorited = favoriteMapper.exists(viewerId, id) > 0;
        return p;
    }

    public Project byShareCode(String code, Long viewerId) {
        Project p = projectMapper.selectByShareCode(code);
        if (p == null) throw new ServiceException("分享码无效");
        if (viewerId == null && (!List.of("submitted","reviewing","shortlisted","awarded").contains(p.status) || !"1".equals(p.shelfStatus)))
            throw new ServiceException("作品未公开");
        projectMapper.incrView(p.projectId);
        if (viewerId != null) p.favorited = favoriteMapper.exists(viewerId, p.projectId) > 0;
        return p;
    }

    public boolean checkName(String name, Long excludeId) {
        return projectMapper.checkName(name, excludeId == null ? 0L : excludeId) == 0;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Project create(Project p) {
        contestService.requireSubmissionPeriod();
        Long userId = SecurityUtils.getUserId();
        ContestConfirm confirm = contestService.requireConfirmed(userId);
        if (p.projectName == null || p.projectName.isBlank()) throw new ServiceException("请填写作品名称");
        if (!checkName(p.projectName, null)) throw new ServiceException("作品名称已存在");
        plans.get(p.track);
        checkSafeUrl(p.demoUrl, "演示地址");
        checkSafeUrl(p.workUrl, "作品访问地址");
        checkSafeUrl(p.coverUrl, "封面链接");
        checkSafeUrl(p.materialUrl, "作品链接");
        p.teamId = confirm.teamId;
        p.userId = teams.lock(p.teamId);
        teams.checkMember(p.teamId,userId);
        checkEditor(p);
        teams.ready(p.teamId);
        teams.checkCapacity(p.teamId);
        confirm = contestService.requireConfirmed(p.userId);
        p.revision = 0;
        p.leaderName = confirm.realName;
        p.leaderNo = confirm.studentNo;
        p.shareCode = genShareCode();
        p.status = "draft";
        p.createBy = SecurityUtils.getUsername();
        projectMapper.insert(p);
        writeLog(p.projectId, "create", "创建作品草稿");
        return p;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void update(Project p) {
        Project exist = forChange(p.projectId);
        if (!"draft".equals(exist.status) && !"returned".equals(exist.status) && !isOperator()) {
            throw new ServiceException("仅草稿或退回修改的作品可编辑");
        }
        checkEditor(exist);
        if (p.track!=null && !p.track.equals(exist.track)) {
            plans.get(p.track);
            if (exist.reviewGroupId!=null || exist.finalScore!=null) throw new ServiceException("已分配评审，不能变更赛道");
        }
        if (p.revision == null) throw new ServiceException("请刷新后再编辑");
        p.status = p.reviewSyncStatus = p.shelfStatus = null;
        p.submitTime = p.reviewSyncTime = null;
        p.voteCount = p.favoriteCount = null;
        if (p.projectName != null && !checkName(p.projectName, p.projectId)) throw new ServiceException("作品名称已存在");
        checkSafeUrl(p.demoUrl, "演示地址");
        checkSafeUrl(p.workUrl, "作品访问地址");
        checkSafeUrl(p.coverUrl, "封面链接");
        checkSafeUrl(p.materialUrl, "作品链接");
        p.updateBy = SecurityUtils.getUsername();
        if (projectMapper.update(p)==0) throw new ServiceException("作品已被他人修改，请刷新后再编辑");
        writeLog(p.projectId, "update", "修改作品信息");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void submit(Long projectId) {
        Project p = forChange(projectId);
        if (isOperator()) {
            contestService.requireSubmissionPeriod();
            teams.ready(p.teamId);
        }
        if (!isOperator() && !p.userId.equals(SecurityUtils.getUserId())) throw new ServiceException("仅队长可提交或删除作品");
        if (!"draft".equals(p.status) && !"returned".equals(p.status)) throw new ServiceException("当前状态不可提交");

        contestService.requireConfirmed(p.userId);
        formConfigService.validate(p.track, p.formData);
        if (p.demoUrl == null || p.demoUrl.isBlank()) throw new ServiceException("请填写演示地址/作品链接");
        checkSafeUrl(p.demoUrl, "演示地址");
        checkSafeUrl(p.workUrl, "作品访问地址");
        Project upd = new Project();
        upd.projectId = projectId;
        upd.revision = p.revision;
        upd.status = "submitted";
        upd.submitTime = new Date();
        upd.updateBy = SecurityUtils.getUsername();
        if (projectMapper.markSubmitted(upd)==0) throw new ServiceException("作品已变化，请重新确认");
        voteService.evictVotableCache(projectId); // 上架/提交后立即可投缓存按新状态重建
        writeLog(projectId, "submit", "提交作品");
        p.status = "submitted";
        reviewSyncService.sync(p);
    }

    /** 队长在投稿期撤回尚未进入评审且没有有效成绩的投稿，撤回后回到草稿。 */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void withdraw(Long projectId) {
        plans.lockEvent();
        Project p = forChange(projectId);
        if (!p.userId.equals(SecurityUtils.getUserId())) throw new ServiceException("仅队长本人可撤回作品");
        if (!"submitted".equals(p.status)) throw new ServiceException("仅已提交且未进入评审的作品可撤回");
        if (p.reviewGroupId != null) throw new ServiceException("作品已分配评审，不能自行撤回");
        if (p.finalScore != null || reviewScoreMapper.countEffectiveByProject(projectId) > 0)
            throw new ServiceException("作品已有有效评审成绩，不能自行撤回");
        if (projectMapper.withdraw(projectId, p.revision, SecurityUtils.getUsername()) == 0)
            throw new ServiceException("作品状态已变化，请刷新后重试");
        voteService.evictVotableCache(projectId);
        writeLog(projectId, "withdraw", "队长撤回投稿，作品恢复为草稿");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(Long projectId) {
        Project p = forChange(projectId);
        if (!isOperator() && !p.userId.equals(SecurityUtils.getUserId())) throw new ServiceException("仅队长可提交或删除作品");
        if (isOperator() && !canRemove()) throw new ServiceException("当前账号没有删除作品权限");
        if (!"draft".equals(p.status) && !isOperator()) throw new ServiceException("仅草稿可删除");
        if (p.finalScore!=null || !reviewScoreMapper.selectByProject(projectId).isEmpty()) throw new ServiceException("已有评审记录，不能删除作品");
        // 级联清理关联数据：投票（含Redis计数）/材料/收藏/评审评分与修订/日志；作品本身保留逻辑删除
        voteService.purgeProject(projectId);
        materialMapper.deleteByProject(projectId);
        favoriteMapper.deleteByProject(projectId);
        reviewScoreMapper.deleteByProject(projectId);
        scoreRevisionMapper.deleteByProject(projectId);
        logMapper.deleteByProject(projectId);
        projectMapper.softDelete(projectId);
    }

    // ---- 过程材料 ----
    @Transactional
    public void supplement(Long id,String link) {
        plans.lockEvent();
        Project work=requireOwned(id);
        if (!work.userId.equals(SecurityUtils.getUserId()) || !contestService.stageActive("review") ||
            plans.requests(work.teamId).stream().noneMatch(row->id.equals(row.get("projectId"))))
            throw new ServiceException("仅队长可在评审期按要求补充材料");
        if (link==null || link.isBlank() || link.length()>500) throw new ServiceException("请填写材料链接");
        checkSafeUrl(link,"补充材料");
        ProjectMaterial item=new ProjectMaterial();
        item.projectId=id;
        item.fileUrl=link.trim();
        item.materialName="评审补充材料";
        item.fileType="link";
        item.sortOrder=0;
        materialMapper.insert(item);
        writeLog(id,"material","队长补充评审材料");
    }

    public List<ProjectMaterial> materials(Long projectId) { return materialMapper.selectByProject(projectId); }

    /** URL 协议白名单：仅允许 http/https，拦截 javascript:/data:/vbscript: 等危险协议（防存储型 XSS） */
    private static void checkSafeUrl(String url, String label) {
        if (url == null || url.isBlank()) return;
        String u = url.trim().toLowerCase();
        if (!u.startsWith("http://") && !u.startsWith("https://") && !u.startsWith("/profile/upload/")) {
            throw new ServiceException(label + "仅支持 http/https 链接");
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void addMaterial(ProjectMaterial m) {
        checkEditor(forChange(m.projectId));
        if (m.fileUrl == null || m.fileUrl.isBlank()) throw new ServiceException("请上传文件");
        checkSafeUrl(m.fileUrl, "材料链接");
        materialMapper.insert(m);
        writeLog(m.projectId, "material", "上传材料：" + m.materialName);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void removeMaterial(Long materialId) {
        Long projectId = materialMapper.selectProjectId(materialId);
        if (projectId == null) throw new ServiceException("材料不存在");
        checkEditor(forChange(projectId));
        materialMapper.deleteById(materialId);
    }

    public List<ProjectLog> logs(Long projectId) { return logMapper.selectByProject(projectId); }

    // ---- 管理端 ----
    public void shelf(Long projectId, String shelfStatus) {
        Project upd = new Project();
        upd.projectId = projectId;
        upd.shelfStatus = shelfStatus;
        upd.updateBy = SecurityUtils.getUsername();
        projectMapper.update(upd);
        voteService.evictVotableCache(projectId); // 下架立即禁止投票
        writeLog(projectId, "shelf", "1".equals(shelfStatus) ? "上架广场" : "下架广场");
    }

    public void changeStatus(Long projectId, String status) {
        if ("returned".equals(status)) throw new ServiceException("退回修改必须填写理由，请使用退回修改操作");
        Project upd = new Project();
        upd.projectId = projectId;
        upd.status = status;
        upd.updateBy = SecurityUtils.getUsername();
        projectMapper.update(upd);
        voteService.evictVotableCache(projectId); // 状态变更立即影响可投性
        writeLog(projectId, "status", "状态变更为 " + status);
    }

    /** 运营退回修改；与 rejected（未入围）分离，并保留理由和操作审计。 */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void returnForModification(Long projectId, String reason) {
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) throw new ServiceException("请填写退回理由");
        if (cleanReason.length() > 1000) throw new ServiceException("退回理由最多1000字");
        plans.lockEvent();
        Project p = forChange(projectId);
        if (!List.of("submitted", "reviewing").contains(p.status) || p.finalScore != null)
            throw new ServiceException("仅未定稿的已提交或评审中作品可退回修改");
        var scores = reviewScoreMapper.selectByProject(projectId);
        for (var score : scores) {
            ScoreRevision snapshot = new ScoreRevision();
            snapshot.projectId = projectId;
            snapshot.expertId = score.expertId;
            snapshot.snapshot = JSON.toJSONString(score);
            scoreRevisionMapper.insert(snapshot);
        }
        if (!scores.isEmpty()) reviewScoreMapper.deleteByProject(projectId);
        if (projectMapper.returnForModification(projectId, p.revision, cleanReason, SecurityUtils.getUsername()) == 0)
            throw new ServiceException("作品状态已变化，请刷新后重试");
        voteService.evictVotableCache(projectId);
        writeLog(projectId, "return", "退回修改：" + cleanReason);
    }

    public boolean syncToReview(Long projectId) {
        Project p = projectMapper.selectById(projectId);
        if (p == null) throw new ServiceException("作品不存在");
        boolean ok = reviewSyncService.sync(p);
        writeLog(projectId, "sync", ok ? "同步评审系统成功" : "同步评审系统失败/未配置");
        return ok;
    }

    // ---- 内部 ----
    private Project forChange(Long id) {
        if (!isOperator()) contestService.requireSubmissionPeriod();
        Project p=requireOwned(id);
        if (p.teamId==null && isOperator()) return p;
        Long leader=teams.lock(p.teamId);
        if (!isOperator()) {
            teams.checkMember(p.teamId,SecurityUtils.getUserId());
            teams.ready(p.teamId);
        }
        // 锁等待期间队长、作品状态或版本可能变化。
        Project current=projectMapper.lockProject(id,p.schoolId,p.contestId);
        if (current==null || !leader.equals(current.userId)) throw new ServiceException("作品归属已变化，请刷新");
        return current;
    }

    private void checkEditor(Project p) {
        if (isOperator()) return;
        if (p.status != null && !"draft".equals(p.status) && !"returned".equals(p.status)) throw new ServiceException("仅能编辑草稿或退回修改的作品");
        if (teams.rules().edit()==0 && !SecurityUtils.getUserId().equals(p.userId)) throw new ServiceException("仅队长可编辑");
    }

    public Project requireOwned(Long projectId) {
        Project p = projectMapper.selectById(projectId);
        if (p == null) throw new ServiceException("作品不存在");
        if (!isOperator() && !contestService.requireConfirmed(SecurityUtils.getUserId()).teamId.equals(p.teamId)) throw new ServiceException("无权操作他人作品");
        return p;
    }

    private boolean isOperator() {
        return SecurityUtils.getLoginUser().getUser().isAdmin()
                || SecurityUtils.hasPermi("contest:project:edit");
    }

    private boolean canRemove() {
        return SecurityUtils.getLoginUser().getUser().isAdmin()
                || SecurityUtils.hasPermi("contest:project:remove");
    }

    private String genShareCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            String code = sb.toString();
            if (projectMapper.selectByShareCode(code) == null) return code;
        }
        throw new ServiceException("分享码生成失败，请重试");
    }

    private void writeLog(Long projectId, String action, String detail) {
        ProjectLog l = new ProjectLog();
        l.projectId = projectId;
        l.operUserId = SecurityUtils.getUserId();
        l.operName = SecurityUtils.getUsername();
        l.action = action;
        l.detail = detail;
        logMapper.insert(l);
    }
}