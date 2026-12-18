package com.ruoyi.contest.review;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.review.domain.ReviewScore;
import com.ruoyi.contest.review.mapper.ReviewScoreMapper;
import com.ruoyi.contest.review.mapper.ScoreRevisionMapper;
import com.ruoyi.contest.service.ContestService;

/** 否决复核、评分看板与成绩定稿 */
@Service
public class ReviewFinalizationService {
    @Autowired private ReviewPlanService plans;
    @Autowired private com.ruoyi.contest.mapper.VoteMapper votes;
    @Autowired private ReviewScoreMapper scoreMapper;
    @Autowired private ScoreRevisionMapper revisionMapper;
    @Autowired private ProjectMapper projectMapper;
    @Autowired private ContestService contestService;

    @Transactional
    public void confirmDq(Long projectId, boolean approve, String reason) {
        plans.lockEvent();
        Project work = projectMapper.selectById(projectId);
        if (work == null) throw new ServiceException("作品不存在");
        if (work.finalScore!=null || !"pending".equals(work.reviewStatus)) throw new ServiceException("仅可复核待处理作品");
        if (approve) {
            projectMapper.updateReviewStatus(projectId, "dq", StringUtils.defaultIfBlank(reason, work.dqReason));
            Project upd = new Project(); upd.projectId = projectId; upd.status = "rejected";
            projectMapper.update(upd);
        } else {
            projectMapper.updateReviewStatus(projectId, "normal", "");
        }
    }

    public List<Map<String, Object>> ranking(String track) {
        var rows=scoreMapper.ranking(track);
        var configs=plans.all();
        var byProject=scoreMapper.totals(com.ruoyi.contest.tenant.SchoolContext.getSchoolId(),com.ruoyi.contest.tenant.SchoolContext.getContestId())
            .stream().collect(java.util.stream.Collectors.groupingBy(s->s.projectId));
        for (var row:rows) {
            Long id=((Number)row.get("project_id")).longValue();
            ReviewPlan plan=configs.get(row.get("track"));
            var scores=byProject.getOrDefault(id,List.of());
            row.put("minimum",plan.minimum);
            row.put("spreadLimit",plan.spread);
            row.put("computed",plan.result(scores,((Number)row.get("valid_votes")).longValue()));
            row.put("needsMaterial",needsMaterial(plan,scores));
        }
        rows.sort(java.util.Comparator.comparing(row->(BigDecimal)(row.get("final_score")!=null?row.get("final_score"):row.get("computed")),java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
        return rows;
    }

    private boolean needsMaterial(ReviewPlan plan,List<ReviewScore> scores) {
        return "return".equals(plan.missing) && scores.stream().anyMatch(s->s.total==null && StringUtils.isBlank(s.redlines));
     }

    public Map<String, Object> workScores(Long projectId) {
        Project work = projectMapper.selectById(projectId);
        if (work==null) throw new ServiceException("作品不存在");
        List<ReviewScore> scores = scoreMapper.selectByProject(projectId);
        Map<String, Object> r = new HashMap<>();
        r.put("decisions",plans.decisions(projectId));
        r.put("plan",plans.get(work.track));
        r.put("work", work); r.put("scores", scores); r.put("revisions", revisionMapper.selectByProject(projectId));
        double avg = scores.stream().filter(s -> s.total != null).mapToDouble(s -> s.total.doubleValue()).average().orElse(0);
        r.put("avgScore", BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        return r;
    }

    @Transactional
    public void finalize(Long projectId, BigDecimal finalScore, String status,String reason) {
        plans.lockEvent();
        Project work = projectMapper.selectById(projectId);
        if (work == null) throw new ServiceException("作品不存在");
        if (!contestService.stageActive("review")) throw new ServiceException("当前不在专家评审阶段");
        if ("pending".equals(work.reviewStatus)) throw new ServiceException("该作品有一票否决待复核，请先完成复核");
        if ("dq".equals(work.reviewStatus)) throw new ServiceException("该作品已取消资格，不能定稿");
        if (!"normal".equals(work.reviewStatus)) throw new ServiceException("当前评审状态不允许定稿");
        String targetStatus = StringUtils.defaultIfBlank(status, "shortlisted");
        if (!java.util.Set.of("shortlisted", "awarded").contains(targetStatus)) throw new ServiceException("定稿状态仅支持 shortlisted/awarded");
        if (finalScore != null && (finalScore.signum() < 0 || finalScore.compareTo(BigDecimal.valueOf(100)) > 0))
            throw new ServiceException("最终成绩须在 0–100 之间");
        List<ReviewScore> scores = scoreMapper.selectByProject(projectId);
        if (work.finalScore!=null) throw new ServiceException("已定稿，请先申请重新开启");
        ReviewPlan plan=plans.get(work.track);
        if (needsMaterial(plan,scores)) throw new ServiceException("请补充材料并由专家重新评分");
        long count=votes.countByProject(projectId);
        BigDecimal computed=plan.result(scores,count);
        if (computed==null) throw new ServiceException("有效评分不足 "+plan.minimum+" 份");
        var totals=scores.stream().map(s->s.total).filter(java.util.Objects::nonNull).toList();
        var spread=java.util.Collections.max(totals).subtract(java.util.Collections.min(totals));
        if (finalScore==null) finalScore=computed;
        if ((spread.doubleValue()>=plan.spread || computed.compareTo(finalScore)!=0) && StringUtils.isBlank(reason))
            throw new ServiceException("分差预警或人工调分须填写复核说明");
        plans.record(projectId,"定稿",Map.of("版本",plan.version,"有效票数",count,"系统分",computed,"最终分",finalScore,"说明",reason));
        projectMapper.updateFinalScore(projectId, finalScore);
        Project upd = new Project(); upd.projectId = projectId; upd.status = targetStatus;
        projectMapper.update(upd);
    }

    @Transactional
    public void reopen(Long id,String reason) {
        plans.lockEvent();
        Project work=projectMapper.selectById(id);
        if (work==null || work.finalScore==null || StringUtils.isBlank(reason) || !contestService.stageActive("review"))
            throw new ServiceException("仅限评审期内重新开启已定稿作品，须填写原因");
        plans.record(id,"重新开启",Map.of("原成绩",work.finalScore,"说明",reason));
        projectMapper.updateFinalScore(id,null);
        Project upd=new Project(); upd.projectId=id; upd.status="reviewing";
        projectMapper.update(upd);
    }
}
