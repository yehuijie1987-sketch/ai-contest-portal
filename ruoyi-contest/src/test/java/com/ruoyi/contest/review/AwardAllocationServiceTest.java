package com.ruoyi.contest.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.ruoyi.contest.domain.AwardResult;
import com.ruoyi.contest.domain.AwardsConfig;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.AwardResultMapper;
import com.ruoyi.contest.mapper.AwardsConfigMapper;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.review.domain.AwardApplyResult;
import com.ruoyi.contest.review.domain.AwardPlan;
import com.ruoyi.contest.review.domain.AwardPlanRow;
import com.ruoyi.contest.service.ContestService;

@ExtendWith(MockitoExtension.class)
class AwardAllocationServiceTest {

    @Mock private ProjectMapper projectMapper;
    @Mock private ContestService contestService;
    @Mock private AwardsConfigMapper awardsConfigMapper;
    @Mock private AwardResultMapper awardResultMapper;
    @InjectMocks private AwardAllocationService service;

    @Test
    void autoAwardPlanExcludesPendingAndDqProjects() {
        Project eligible = project(1L, "合格作品", "A", "shortlisted", "normal", "90", 5);
        Project pending = project(2L, "待复核作品", "A", "shortlisted", "pending", "99", 20);
        Project dq = project(3L, "取消资格作品", "A", "shortlisted", "dq", "98", 30);
        stubPlan(List.of(eligible, pending, dq), List.of(award(1L, "一等奖", "first", "ALL", 3)));

        AwardPlan plan = service.autoAwardPlan();

        assertEquals(1, plan.eligibleCount);
        assertEquals(List.of(1L), projectIds(plan.rows));
        assertTrue(plan.warnings.contains("一等奖 名额 3，符合条件仅 1 件"));
    }

    @Test
    void autoAwardPlanRespectsQuotaAndTrack() {
        Project first = project(1L, "A赛道第一", "A", "shortlisted", "normal", "90", 1);
        Project second = project(2L, "A赛道第二", "A", "shortlisted", "normal", "80", 2);
        Project otherTrack = project(3L, "B赛道作品", "B", "shortlisted", "normal", "99", 3);
        stubPlan(List.of(first, second, otherTrack), List.of(award(1L, "A赛道奖", "first", "A", 1)));

        AwardPlan plan = service.autoAwardPlan();

        assertEquals(1, plan.rows.size());
        assertEquals(1L, plan.rows.get(0).projectId);
        assertEquals(1, plan.rows.get(0).rankNo);
    }

    @Test
    void autoAwardPlanBreaksScoreTiesByVotesThenProjectId() {
        Project lowVotes = project(1L, "低票作品", "A", "shortlisted", "normal", "90", 5);
        Project highVotesLargerId = project(3L, "同票大ID", "A", "shortlisted", "normal", "90", 10);
        Project highVotesSmallerId = project(2L, "同票小ID", "A", "shortlisted", "normal", "90", 10);
        stubPlan(List.of(lowVotes, highVotesLargerId, highVotesSmallerId),
                List.of(award(1L, "一等奖", "first", "ALL", 2)));

        AwardPlan plan = service.autoAwardPlan();

        assertEquals(List.of(2L, 3L), projectIds(plan.rows));
        assertEquals(List.of(1, 2), plan.rows.stream().map(row -> row.rankNo).toList());
        assertTrue(plan.warnings.contains("一等奖 名额边界存在同分/同票，已按票数、作品ID确定顺序"));
    }

    @Test
    void autoAwardPlanAssignsEachProjectOnlyOnceAcrossAwards() {
        Project first = project(1L, "作品一", "A", "shortlisted", "normal", "95", 1);
        Project second = project(2L, "作品二", "A", "shortlisted", "normal", "90", 2);
        stubPlan(List.of(first, second), List.of(
                award(1L, "一等奖", "first", "ALL", 2),
                award(2L, "二等奖", "second", "ALL", 2)));

        AwardPlan plan = service.autoAwardPlan();

        assertEquals(2, plan.rows.size());
        assertEquals(2, projectIds(plan.rows).stream().distinct().count());
        assertTrue(plan.rows.stream().allMatch(row -> row.awardId.equals(1L)));
        assertTrue(plan.warnings.contains("二等奖 名额 2，符合条件仅 0 件"));
    }

    @Test
    void autoAwardPlanSelectsPopularAwardByVotesBeforeFinalScore() {
        Project moreVotes = project(1L, "高票低分", "A", "submitted", "normal", "50", 100);
        Project higherScore = project(2L, "低票高分", "A", "shortlisted", "normal", "99", 10);
        stubPlan(List.of(moreVotes, higherScore), List.of(award(1L, "最佳人气奖", "popular", "ALL", 1)));

        AwardPlan plan = service.autoAwardPlan();

        assertEquals(List.of(1L), projectIds(plan.rows));
        assertEquals(new BigDecimal("50"), plan.rows.get(0).finalScore);
    }

    @Test
    void autoAwardApplyPersistsRowsAndReturnsTypedResult() {
        Project selected = project(1L, "获奖作品", "A", "shortlisted", "normal", "95", 10);
        stubPlan(List.of(selected), List.of(award(1L, "一等奖", "first", "ALL", 1)));
        when(contestService.stageActive("review")).thenReturn(true);

        AwardApplyResult result = service.autoAwardApply();

        assertEquals(1, result.count);
        assertEquals(List.of(1L), projectIds(result.rows));
        assertTrue(result.warnings.isEmpty());
        ArgumentCaptor<AwardResult> captor = ArgumentCaptor.forClass(AwardResult.class);
        verify(awardResultMapper, times(1)).upsert(captor.capture());
        AwardResult saved = captor.getValue();
        assertEquals(1L, saved.projectId);
        assertEquals(1L, saved.awardId);
        assertEquals(new BigDecimal("95"), saved.finalScore);
        assertEquals(1, saved.rankNo);
        assertEquals("0", saved.publicityStatus);
    }

    private void stubPlan(List<Project> projects, List<AwardsConfig> awards) {
        when(projectMapper.selectReviewPool()).thenReturn(projects);
        when(awardsConfigMapper.selectList(any(AwardsConfig.class))).thenReturn(awards);
        when(awardResultMapper.selectList(any(AwardResult.class))).thenReturn(List.of());
    }

    private static Project project(Long id, String name, String track, String status,
            String reviewStatus, String finalScore, Integer voteCount) {
        Project project = new Project();
        project.projectId = id;
        project.projectName = name;
        project.track = track;
        project.status = status;
        project.reviewStatus = reviewStatus;
        project.finalScore = new BigDecimal(finalScore);
        project.voteCount = voteCount;
        return project;
    }

    private static AwardsConfig award(Long id, String name, String level, String track, Integer quota) {
        AwardsConfig award = new AwardsConfig();
        award.awardId = id;
        award.awardName = name;
        award.awardLevel = level;
        award.track = track;
        award.quota = quota;
        return award;
    }

    private static List<Long> projectIds(List<AwardPlanRow> rows) {
        return rows.stream().map(row -> row.projectId).toList();
    }
}
