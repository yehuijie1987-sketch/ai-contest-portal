package com.ruoyi.contest.review;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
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

/** 自动划奖服务。 */
@Service
public class AwardAllocationService {

    @Autowired private ProjectMapper projectMapper;
    @Autowired private ContestService contestService;
    @Autowired private AwardsConfigMapper awardsConfigMapper;
    @Autowired private AwardResultMapper awardResultMapper;

    /** 划奖预览：A/B 分榜按名额，排除 pending/dq；同分按票数降序、作品ID升序；最佳人气奖取投票榜 */
    public AwardPlan autoAwardPlan() {
        List<Project> pool = projectMapper.selectReviewPool();
        List<Project> finalized = pool.stream().filter(w -> w.finalScore != null
                && ("shortlisted".equals(w.status) || "awarded".equals(w.status))
                && "normal".equals(w.reviewStatus)).collect(Collectors.toList());
        List<Project> votable = pool.stream().filter(w -> "normal".equals(w.reviewStatus) && !"rejected".equals(w.status)).collect(Collectors.toList());
        AwardsConfig aq = new AwardsConfig(); aq.status = "0";
        List<AwardsConfig> awards = awardsConfigMapper.selectList(aq);
        List<AwardPlanRow> rows = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Set<Long> used = new HashSet<>();
        for (AwardsConfig a : awards) {
            int quota = a.quota == null ? 0 : a.quota;
            if (quota <= 0) continue;
            boolean popular = "popular".equals(a.awardLevel);
            List<Project> candidates = (popular ? votable : finalized).stream()
                    .filter(w -> !used.contains(w.projectId))
                    .filter(w -> popular || "ALL".equals(a.track) || a.track.equals(w.track))
                    .collect(Collectors.toList());
            candidates.sort((x, y) -> {
                if (popular) {
                    int c = Long.compare(y.voteCount == null ? 0 : y.voteCount, x.voteCount == null ? 0 : x.voteCount);
                    if (c != 0) return c;
                }
                BigDecimal xf = x.finalScore == null ? BigDecimal.ZERO : x.finalScore;
                BigDecimal yf = y.finalScore == null ? BigDecimal.ZERO : y.finalScore;
                int c = yf.compareTo(xf);
                if (c != 0) return c;
                long xv = x.voteCount == null ? 0 : x.voteCount, yv = y.voteCount == null ? 0 : y.voteCount;
                c = Long.compare(yv, xv);
                if (c != 0) return c;
                return x.projectId.compareTo(y.projectId);
            });
            if (candidates.size() < quota) warnings.add(a.awardName + " 名额 " + quota + "，符合条件仅 " + candidates.size() + " 件");
            List<Project> selected = candidates.subList(0, Math.min(quota, candidates.size()));
            for (int i = 0; i < selected.size(); i++) {
                Project w = selected.get(i);
                AwardPlanRow row = new AwardPlanRow();
                row.projectId = w.projectId; row.projectName = w.projectName;
                row.track = w.track; row.awardId = a.awardId; row.awardName = a.awardName;
                row.awardLevel = a.awardLevel; row.finalScore = w.finalScore; row.rankNo = i + 1;
                rows.add(row); used.add(w.projectId);
            }
            if (!selected.isEmpty() && candidates.size() > selected.size()) {
                Project last = selected.get(selected.size() - 1), next = candidates.get(selected.size());
                boolean tie = popular ? (last.voteCount == next.voteCount) : (last.finalScore != null && last.finalScore.compareTo(next.finalScore) == 0);
                if (tie) warnings.add(a.awardName + " 名额边界存在同分/同票，已按票数、作品ID确定顺序");
            }
        }
        int existing = awardResultMapper.selectList(new AwardResult()).size();
        if (existing > 0) warnings.add("已有 " + existing + " 条人工获奖记录，应用时将按本预览更新对应作品");
        AwardPlan plan = new AwardPlan();
        plan.rows = rows; plan.warnings = warnings; plan.eligibleCount = finalized.size();
        plan.rule = "按奖项顺序划奖；A/B分榜按最终成绩，最佳人气奖按票数；同分依次按票数、作品ID；pending/dq排除；同一作品只获一个奖项";
        return plan;
    }

    /** 一键应用划奖结果（先公示前预览；同一作品结果幂等更新） */
    @Transactional
    public AwardApplyResult autoAwardApply() {
        if (!contestService.stageActive("review") && !contestService.stageActive("publicity"))
            throw new ServiceException("当前不在评审或公示阶段");
        AwardPlan plan = autoAwardPlan();
        List<AwardPlanRow> rows = plan.rows;
        if (rows.isEmpty()) throw new ServiceException("没有符合划奖条件的作品");
        for (AwardPlanRow row : rows) {
            AwardResult ar = new AwardResult();
            ar.projectId = row.projectId; ar.awardId = row.awardId;
            ar.finalScore = row.finalScore; ar.rankNo = row.rankNo;
            ar.publicityStatus = "0";
            awardResultMapper.upsert(ar);
        }
        AwardApplyResult result = new AwardApplyResult();
        result.count = rows.size(); result.rows = rows; result.warnings = plan.warnings;
        return result;
    }
}
