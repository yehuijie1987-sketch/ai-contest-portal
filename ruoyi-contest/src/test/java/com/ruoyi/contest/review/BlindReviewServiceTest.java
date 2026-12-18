package com.ruoyi.contest.review;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.review.domain.Expert;
import com.ruoyi.contest.review.domain.ExpertWorkView;
import com.ruoyi.contest.review.mapper.ExpertMapper;

@ExtendWith(MockitoExtension.class)
class BlindReviewServiceTest {
    @Mock private ExpertMapper expertMapper;
    @Mock private ProjectMapper projectMapper;
    @Mock ReviewPlanService plans;
    @InjectMocks private BlindReviewService service;

    @Test
    void expertViewContainsOnlyWhitelistedFieldsAndSanitizesForm() {
        Expert expert = new Expert(); expert.userId = 9L; expert.groupId = 2L;
        when(expertMapper.selectByUserId(9L)).thenReturn(expert);
        Project p = project(); p.reviewGroupId = 2L;
        when(plans.all()).thenReturn(java.util.Map.of("A",ReviewPlan.defaultPlan("A")));
        when(projectMapper.selectByReviewGroup(2L)).thenReturn(List.of(p));

        List<ExpertWorkView> result = service.myWorks(9L);

        assertEquals(1, result.size());
        ExpertWorkView view = result.get(0);
        assertEquals(1L, view.projectId);
        assertFalse(view.formData.contains("leaderName"));
        assertFalse(view.formData.contains("studentNo"));
        assertFalse(view.formData.contains("teamMembers"));
        assertTrue(view.formData.contains("innovation"));
        assertTrue(view.formData.contains("work_type"));
        assertTrue(java.util.Arrays.stream(view.getClass().getDeclaredFields())
                .noneMatch(f -> java.util.Set.of("leaderName", "leaderNo", "teamMembers", "teacherName", "userId").contains(f.getName())));
    }

    @Test
    void workForExpertRejectsCrossGroupAccess() {
        Expert expert = new Expert(); expert.userId = 9L; expert.groupId = 2L;
        when(expertMapper.selectByUserId(9L)).thenReturn(expert);
        Project p = project(); p.reviewGroupId = 3L;
        when(projectMapper.selectById(1L)).thenReturn(p);
        assertThrows(ServiceException.class, () -> service.workForExpert(9L, 1L));
    }

    private static Project project() {
        Project p = new Project();
        p.projectId = 1L; p.projectName = "盲评作品"; p.track = "A";
        p.leaderName = "学生姓名"; p.leaderNo = "2026001"; p.teamMembers = "成员";
        p.teacherName = "指导教师"; p.userId = 100L;
        p.formData = "{\"leaderName\":\"学生姓名\",\"studentNo\":\"2026001\",\"teamMembers\":\"成员\",\"innovation\":\"创新内容\",\"work_type\":\"app\"}";
        return p;
    }
}
