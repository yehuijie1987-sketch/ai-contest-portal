package com.ruoyi.contest.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.domain.ProjectLog;
import com.ruoyi.contest.mapper.FavoriteMapper;
import com.ruoyi.contest.mapper.ProjectLogMapper;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.mapper.ProjectMaterialMapper;
import com.ruoyi.contest.review.ReviewPlanService;
import com.ruoyi.contest.review.mapper.ReviewScoreMapper;
import com.ruoyi.contest.review.mapper.ScoreRevisionMapper;
import com.ruoyi.contest.review.domain.ReviewScore;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProjectServiceTest {
    @Mock private TeamService teams;
    @Mock private ReviewPlanService plans;
    @Mock private ProjectMapper projectMapper;
    @Mock private ProjectMaterialMapper materialMapper;
    @Mock private ProjectLogMapper logMapper;
    @Mock private FavoriteMapper favoriteMapper;
    @Mock private ContestService contestService;
    @Mock private FormConfigService formConfigService;
    @Mock private ReviewSyncService reviewSyncService;
    @Mock private VoteService voteService;
    @Mock private ReviewScoreMapper reviewScoreMapper;
    @Mock private ScoreRevisionMapper scoreRevisionMapper;
    @InjectMocks private ProjectService service;

    private MockedStatic<SecurityUtils> security;

    @AfterEach
    void closeSecurity() {
        if (security != null) security.close();
    }

    @Test
    void leaderCanWithdrawUnassignedSubmittedWorkWithoutEffectiveScore() {
        Project work = work("submitted");
        actAs(7L, false);
        stubOwned(work, 7L, false);
        when(projectMapper.withdraw(1L, 3, "tester")).thenReturn(1);

        service.withdraw(1L);

        verify(plans).lockEvent();
        verify(projectMapper).withdraw(1L, 3, "tester");
        verify(voteService).evictVotableCache(1L);
        assertLog("withdraw", "队长撤回投稿", 7L);
    }

    @Test
    void nonLeaderCannotWithdraw() {
        Project work = work("submitted");
        actAs(8L, false);
        stubOwned(work, 8L, false);

        assertThrows(ServiceException.class, () -> service.withdraw(1L));

        verify(projectMapper, never()).withdraw(anyLong(), any(), anyString());
    }

    @Test
    void withdrawRejectsClosedSubmissionPeriod() {
        actAs(7L, false);
        doThrow(new ServiceException("当前不在投稿时段")).when(contestService).requireSubmissionPeriod();

        assertThrows(ServiceException.class, () -> service.withdraw(1L));

        verify(projectMapper, never()).selectById(anyLong());
    }

    @Test
    void withdrawRejectsReviewingOrAssignedWork() {
        Project reviewing = work("reviewing");
        actAs(7L, false);
        stubOwned(reviewing, 7L, false);
        assertThrows(ServiceException.class, () -> service.withdraw(1L));

        Project assigned = work("submitted");
        assigned.reviewGroupId = 2L;
        stubOwned(assigned, 7L, false);
        assertThrows(ServiceException.class, () -> service.withdraw(1L));

        verify(projectMapper, never()).withdraw(anyLong(), any(), anyString());
    }

    @Test
    void withdrawRejectsEffectiveScoreButAllowsIncompleteScoreRecord() {
        Project scored = work("submitted");
        actAs(7L, false);
        stubOwned(scored, 7L, false);
        when(reviewScoreMapper.countEffectiveByProject(1L)).thenReturn(1);
        assertThrows(ServiceException.class, () -> service.withdraw(1L));

        Project incomplete = work("submitted");
        stubOwned(incomplete, 7L, false);
        when(reviewScoreMapper.countEffectiveByProject(1L)).thenReturn(0);
        when(projectMapper.withdraw(1L, 3, "tester")).thenReturn(1);
        assertDoesNotThrow(() -> service.withdraw(1L));
    }

    @Test
    void returnedWorkCanBeSubmittedAgainButRejectedWorkCannot() {
        Project returned = work("returned");
        actAs(7L, false);
        stubOwned(returned, 7L, false);
        when(projectMapper.markSubmitted(any(Project.class))).thenReturn(1);

        service.submit(1L);

        verify(formConfigService).validate("A", "{}");
        verify(projectMapper).markSubmitted(argThat(p -> "submitted".equals(p.status) && p.revision == 3));
        verify(reviewSyncService).sync(returned);

        Project rejected = work("rejected");
        stubOwned(rejected, 7L, false);
        assertThrows(ServiceException.class, () -> service.submit(1L));
        verify(projectMapper, times(1)).markSubmitted(any(Project.class));
    }

    @Test
    void adminCanReturnSubmittedWorkWithReasonAndAudit() {
        Project work = work("reviewing");
        actAs(1L, true);
        stubOwned(work, 1L, true);
        when(projectMapper.returnForModification(1L, 3, "请补充测试说明", "tester")).thenReturn(1);
        ReviewScore score = new ReviewScore();
        score.projectId = 1L;
        score.expertId = 9L;
        when(reviewScoreMapper.selectByProject(1L)).thenReturn(List.of(score));

        service.returnForModification(1L, "  请补充测试说明  ");

        verify(projectMapper).returnForModification(1L, 3, "请补充测试说明", "tester");
        verify(scoreRevisionMapper).insert(argThat(snapshot -> snapshot.expertId.equals(9L) && snapshot.snapshot.contains("expertId")));
        verify(reviewScoreMapper).deleteByProject(1L);
        verify(voteService).evictVotableCache(1L);
        assertLog("return", "退回修改：请补充测试说明", 1L);
    }

    @Test
    void returnRequiresReasonAndRejectsFinalizedOrRejectedWork() {
        actAs(1L, true);
        assertThrows(ServiceException.class, () -> service.returnForModification(1L, " "));

        Project finalized = work("reviewing");
        finalized.finalScore = new BigDecimal("90.00");
        stubOwned(finalized, 1L, true);
        assertThrows(ServiceException.class, () -> service.returnForModification(1L, "理由"));

        Project rejected = work("rejected");
        stubOwned(rejected, 1L, true);
        assertThrows(ServiceException.class, () -> service.returnForModification(1L, "理由"));

        verify(projectMapper, never()).returnForModification(anyLong(), any(), anyString(), anyString());
    }

    @Test
    void contestOperatorCanReturnWithoutBeingSuperAdmin() {
        Project work = work("submitted");
        actAs(20L, false);
        security.when(() -> SecurityUtils.hasPermi("contest:project:edit")).thenReturn(true);
        stubOwned(work, 20L, true);
        when(projectMapper.returnForModification(1L, 3, "请修改材料", "tester")).thenReturn(1);

        service.returnForModification(1L, "请修改材料");

        verify(projectMapper).returnForModification(1L, 3, "请修改材料", "tester");
        verify(contestService, never()).requireSubmissionPeriod();
    }

    @Test
    void editPermissionWithoutRemoveCannotDeleteAnyWork() {
        Project work = work("submitted");
        actAs(20L, false);
        security.when(() -> SecurityUtils.hasPermi("contest:project:edit")).thenReturn(true);
        stubOwned(work, 20L, true);

        assertThrows(ServiceException.class, () -> service.delete(1L));

        verify(projectMapper, never()).softDelete(anyLong());
        verify(reviewScoreMapper, never()).deleteByProject(anyLong());
    }

    @Test
    void createAcceptsRelativeLocalUploadUrl() {
        actAs(7L, false);
        ContestConfirm confirm = new ContestConfirm();
        confirm.userId = 7L;
        confirm.teamId = 3L;
        confirm.confirmStatus = "0";
        confirm.realName = "测试队长";
        confirm.studentNo = "S001";
        when(contestService.requireConfirmed(7L)).thenReturn(confirm);
        when(contestService.requireConfirmed(3L)).thenReturn(confirm);
        when(teams.lock(3L)).thenReturn(3L);
        when(teams.rules()).thenReturn(new TeamService.Rules(1, 5, 3, 1));
        Project input = new Project();
        input.projectName = "本地上传作品";
        input.track = "A";
        input.demoUrl = "/profile/upload/2026/12/28/demo.mp4";

        service.create(input);

        verify(projectMapper).insert(input);
        verify(projectMapper).checkName("本地上传作品", 0L);
    }

    @Test
    void genericStatusChangeCannotBypassReturnReason() {
        actAs(1L, true);
        assertThrows(ServiceException.class, () -> service.changeStatus(1L, "returned"));
        verify(projectMapper, never()).update(any(Project.class));
        verify(logMapper, never()).insert(any(ProjectLog.class));
    }

    private Project work(String status) {
        Project work = new Project();
        work.projectId = 1L;
        work.schoolId = 1L;
        work.contestId = 1L;
        work.teamId = 2L;
        work.userId = 7L;
        work.revision = 3;
        work.status = status;
        work.track = "A";
        work.formData = "{}";
        work.demoUrl = "https://example.com/demo.mp4";
        return work;
    }

    private void actAs(Long userId, boolean admin) {
        security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getUserId).thenReturn(userId);
        security.when(SecurityUtils::getUsername).thenReturn("tester");
        LoginUser loginUser = mock(LoginUser.class);
        SysUser user = mock(SysUser.class);
        when(loginUser.getUser()).thenReturn(user);
        when(user.isAdmin()).thenReturn(admin);
        security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
    }

    private void stubOwned(Project work, Long currentUserId, boolean admin) {
        when(projectMapper.selectById(1L)).thenReturn(work);
        if (!admin) {
            ContestConfirm confirm = new ContestConfirm();
            confirm.userId = currentUserId;
            confirm.teamId = work.teamId;
            confirm.confirmStatus = "0";
            when(contestService.requireConfirmed(currentUserId)).thenReturn(confirm);
        }
        when(teams.lock(work.teamId)).thenReturn(work.userId);
        when(projectMapper.lockProject(1L, 1L, 1L)).thenReturn(work);
    }

    private void assertLog(String action, String detailPrefix, Long operatorId) {
        ArgumentCaptor<ProjectLog> captor = ArgumentCaptor.forClass(ProjectLog.class);
        verify(logMapper, atLeastOnce()).insert(captor.capture());
        ProjectLog log = captor.getValue();
        assertEquals(action, log.action);
        assertTrue(log.detail.startsWith(detailPrefix));
        assertEquals(operatorId, log.operUserId);
    }
}
