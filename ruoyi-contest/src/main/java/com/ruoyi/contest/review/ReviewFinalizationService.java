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
    @Autowired private ReviewScoreMapper scoreMapper;
    @Autowired private ScoreRevisionMapper revisionMapper;
    @Autowired private ProjectMapper projectMapper;
    @Autowired private ContestService contestService;

    @Transactional
    public void confirmDq(Long projectId, boolean approve, String reason) {
        Project work = projectMapper.selectById(projectId);
        if (work == null) throw new ServiceException("作品不存在");
        if (approve) {
            projectMapper.updateReviewStatus(projectId, "dq", StringUtils.defaultIfBlank(reason, work.dqReason));
            Project upd = new Project(); upd.projectId = projectId; upd.status = "rejected";
            projectMapper.update(upd);
        } else {
            projectMapper.updateReviewStatus(projectId, "normal", "");
        }
    }

    public List<Map<String, Object>> ranking(String track) { return scoreMapper.ranking(track); }

    public Map<String, Object> workScores(Long projectId) {
        Project work = projectMapper.selectById(projectId);
        List<ReviewScore> scores = scoreMapper.selectByProject(projectId);
        Map<String, Object> r = new HashMap<>();
        r.put("work", work); r.put("scores", scores); r.put("revisions", revisionMapper.selectByProject(projectId));
        double avg = scores.stream().filter(s -> s.total != null).mapToDouble(s -> s.total.doubleValue()).average().orElse(0);
        r.put("avgScore", BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        return r;
    }

    @Transactional
    public void finalize(Long projectId, BigDecimal finalScore, String status) {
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
        boolean hasValidScore = scores.stream().anyMatch(s -> s.total != null);
        if (!hasValidScore) throw new ServiceException("尚无有效评分，不能定稿");
        if (finalScore == null) {
            double avg = scores.stream().filter(s -> s.total != null).mapToDouble(s -> s.total.doubleValue()).average().orElse(0);
            finalScore = BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP);
        }
        projectMapper.updateFinalScore(projectId, finalScore);
        Project upd = new Project(); upd.projectId = projectId; upd.status = targetStatus;
        projectMapper.update(upd);
    }
}
