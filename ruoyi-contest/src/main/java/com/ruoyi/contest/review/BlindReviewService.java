package com.ruoyi.contest.review;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.review.domain.Expert;
import com.ruoyi.contest.review.domain.ExpertWorkView;
import com.ruoyi.contest.review.mapper.ExpertMapper;

/** 专家盲评查询：评审组归属校验与类型化身份白名单视图 */
@Service
public class BlindReviewService {
    @Autowired private ReviewPlanService plans;
    @Autowired private ExpertMapper expertMapper;
    @Autowired private ProjectMapper projectMapper;

    public List<ExpertWorkView> myWorks(Long expertUserId) {
        Expert expert = expertMapper.selectByUserId(expertUserId);
        if (expert == null || expert.groupId == null) return new ArrayList<>();
        var configs=plans.all();
        return projectMapper.selectByReviewGroup(expert.groupId).stream()
            .filter(w->!configs.get(w.track).avoid || !ReviewAssignmentService.conflict(w,expert))
            .map(w->view(w,configs.get(w.track))).toList();
    }

    public ExpertWorkView workForExpert(Long expertUserId, Long projectId) {
        Expert expert = expertMapper.selectByUserId(expertUserId);
        if (expert == null || expert.groupId == null) throw new ServiceException("您不是评审专家");
        Project work = projectMapper.selectById(projectId);
        if (work == null) throw new ServiceException("作品不存在");
        if (!expert.groupId.equals(work.reviewGroupId)) throw new ServiceException("该作品不在您的评审组内");
        var plan=plans.get(work.track);
        if (plan.avoid && ReviewAssignmentService.conflict(work,expert)) throw new ServiceException("指导教师须回避");
        return view(work,plan);
    }

    private ExpertWorkView view(Project work,ReviewPlan plan) {
        var v=ExpertWorkView.from(work);
        if (!plan.blind) v.author=work.leaderName;
        return v;
    }
}
