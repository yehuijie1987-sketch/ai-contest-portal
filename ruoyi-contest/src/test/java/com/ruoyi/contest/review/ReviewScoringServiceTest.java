package com.ruoyi.contest.review;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.review.domain.Expert;
import com.ruoyi.contest.review.domain.ReviewScore;
import com.ruoyi.contest.review.domain.ScoreRevision;
import com.ruoyi.contest.review.domain.ScoreSubmitRequest;
import com.ruoyi.contest.review.mapper.ExpertMapper;
import com.ruoyi.contest.review.mapper.ReviewScoreMapper;
import com.ruoyi.contest.review.mapper.ScoreRevisionMapper;
import com.ruoyi.contest.service.ContestService;

@ExtendWith(MockitoExtension.class)
class ReviewScoringServiceTest {
    @Mock private ExpertMapper expertMapper;
    @Mock private ReviewScoreMapper scoreMapper;
    @Mock private ScoreRevisionMapper revisionMapper;
    @Mock private ProjectMapper projectMapper;
    @Mock private ContestService contestService;
    @Mock ReviewPlanService plans;
    @InjectMocks private ReviewScoringService service;

    @Test
    void submitScoreCalculatesPercentageAndDeduction() {
        stubValidWork();
        ScoreSubmitRequest request = requestWithValidSubs();
        request.deductions = java.util.List.of("no_prompt");

        ReviewScore result = service.submitScore(9L, 1L, request);

        assertEquals(new BigDecimal("82.10"), result.total);
        assertEquals(3, result.deductionTotal);
        assertEquals("no_prompt", result.deductions);
        verify(scoreMapper).upsert(result);
        verify(revisionMapper).insert(org.mockito.ArgumentMatchers.any(ScoreRevision.class));
    }

    @Test
    void submitScoreRejectsValueAboveDimensionMaximum() {
        stubValidWork();
        ScoreSubmitRequest request = requestWithValidSubs();
        request.subs.get(0).v = new BigDecimal("20.1");
        assertThrows(ServiceException.class, () -> service.submitScore(9L, 1L, request));
    }

    private void stubValidWork() {
        Expert expert = new Expert(); expert.userId = 9L; expert.groupId = 2L;
        when(expertMapper.selectByUserId(9L)).thenReturn(expert);
        Project work = new Project(); work.projectId = 1L; work.track = "A"; work.status="submitted";
        work.reviewGroupId = 2L; work.reviewStatus = "normal";
        when(projectMapper.selectById(1L)).thenReturn(work);
        when(expertMapper.countByGroup(2L)).thenReturn(3);
        when(plans.get("A")).thenReturn(ReviewPlan.defaultPlan("A"));
        when(contestService.stageActive("review")).thenReturn(true);
    }

    static ScoreSubmitRequest requestWithValidSubs() {
        ScoreSubmitRequest request = new ScoreSubmitRequest();
        for (ReviewConfig.Dim dim : ReviewConfig.TRACK_A) {
            ScoreSubmitRequest.SubScore sub = new ScoreSubmitRequest.SubScore();
            sub.v = BigDecimal.valueOf(Math.round(dim.max * 0.85 * 10) / 10.0);
            sub.miss = false;
            request.subs.add(sub);
        }
        return request;
    }
}
