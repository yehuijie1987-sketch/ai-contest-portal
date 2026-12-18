package com.ruoyi.contest.review;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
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

/** 专家评分、百分制折算、扣分、红线与修订留痕 */
@Service
public class ReviewScoringService {
    @Autowired private ReviewPlanService plans;
    @Autowired private ExpertMapper expertMapper;
    @Autowired private ReviewScoreMapper scoreMapper;
    @Autowired private ScoreRevisionMapper revisionMapper;
    @Autowired private ProjectMapper projectMapper;
    @Autowired private ContestService contestService;

    @Transactional
    public ReviewScore submitScore(Long expertUserId, Long projectId, ScoreSubmitRequest body) {
        plans.lockEvent();
        Expert expert = expertMapper.selectByUserId(expertUserId);
        if (expert == null) throw new ServiceException("您不是评审专家");
        Project work = projectMapper.selectById(projectId);
        if (work == null) throw new ServiceException("作品不存在");
        if (!contestService.stageActive("review")) throw new ServiceException("当前不在专家评审阶段");
        if (expert.groupId == null || !expert.groupId.equals(work.reviewGroupId)) throw new ServiceException("该作品不在您的评审组内");
        if ("dq".equals(work.reviewStatus)) throw new ServiceException("该作品已取消资格");

        if (!List.of("submitted","reviewing","shortlisted","awarded").contains(work.status)) throw new ServiceException("作品尚未提交");
        if (work.finalScore!=null) throw new ServiceException("成绩已定稿，不能改分");
        ReviewPlan plan=plans.get(work.track);
        if (expertMapper.countByGroup(expert.groupId)<plan.reviewers) throw new ServiceException("本组专家人数不足，请联系管理员");
        if (plan.version!=body.version) throw new ServiceException("评分表已更新，请重新加载");
        if (plan.requireComment && StringUtils.isBlank(body.comment)) throw new ServiceException("请填写评语");
        if (plan.avoid && ReviewAssignmentService.conflict(work,expert)) throw new ServiceException("指导教师须回避");
        List<ReviewConfig.Dim> defs = plan.dimensions;
        if (body.subs == null || body.subs.size() != defs.size()) throw new ServiceException("评分维度需要 " + defs.size() + " 项");
        List<double[]> parsed = new ArrayList<>();
        boolean anyScored = false, anyEmpty = false;
        JSONArray subsOut = new JSONArray();
        for (int i = 0; i < defs.size(); i++) {
            ScoreSubmitRequest.SubScore it = body.subs.get(i);
            int max = defs.get(i).max;
            boolean miss = it != null && Boolean.TRUE.equals(it.miss);
            JSONObject so = new JSONObject();
            if (miss) {
                so.put("v", null); so.put("miss", true); parsed.add(new double[]{"zero".equals(plan.missing)?0:-1, 1});
            } else {
                BigDecimal raw = it == null ? null : it.v;
                if (raw == null) {
                    so.put("v", null); so.put("miss", false); parsed.add(new double[]{-1, 0}); anyEmpty = true;
                } else {
                    double n = raw.doubleValue();
                    if (n < 0 || n > max) throw new ServiceException("「" + defs.get(i).name + "」分数须为 0–" + max);
                    n = raw.setScale(plan.precision,RoundingMode.HALF_UP).doubleValue();
                    so.put("v", n); so.put("miss", false); parsed.add(new double[]{n, 0}); anyScored = true;
                }
            }
            subsOut.add(so);
        }

        List<Integer> redlines = new ArrayList<>();
        if (body.redlines != null) for (Integer idx : body.redlines) {
            if (idx != null && idx >= 0 && idx < plan.redlines.size() && !redlines.contains(idx)) redlines.add(idx);
        }
        String redlineNote = StringUtils.substring(StringUtils.trimToEmpty(body.redlineNote), 0, 2000);
        if (!redlines.isEmpty() && StringUtils.isBlank(redlineNote)) throw new ServiceException("勾选红线时必须填写依据");
        if (anyEmpty && !("return".equals(plan.missing) && parsed.stream().anyMatch(v->v[1]==1))) {
            if (redlines.isEmpty()) throw new ServiceException("每个评分维度须打分或勾选「材料缺失」");
            if (anyScored) throw new ServiceException("仅标红线时请全部留空，或全部打完");
        }

        BigDecimal[] dims = new BigDecimal[Math.max(6,defs.size())];
        for (int d = 0; d < defs.size(); d++) {
            double v = parsed.get(d)[0]; dims[d] = v >= 0 ? BigDecimal.valueOf(v) : null;
        }
        double earned = 0, maxSum = 0; int scoredCount = 0;
        for (int i = 0; i < defs.size(); i++) if (parsed.get(i)[0] >= 0) {
            earned += parsed.get(i)[0]; maxSum += defs.get(i).max; scoredCount++;
        }
        BigDecimal baseTotal = scoredCount > 0 ? BigDecimal.valueOf(earned / maxSum * 100).setScale(2, RoundingMode.HALF_UP) : null;
        List<String> deductions = new ArrayList<>();
        if (body.deductions != null) for (String k : body.deductions) {
            if (plan.deductions.stream().anyMatch(x -> x.key.equals(k)) && !deductions.contains(k)) deductions.add(k);
        }
        int dedTotal = plan.deductions.stream().filter(d->deductions.contains(d.key)).mapToInt(d->d.points).sum();
        BigDecimal total = baseTotal == null ? null : baseTotal.subtract(BigDecimal.valueOf(dedTotal)).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        ReviewScore s = new ReviewScore();
        s.planVersion=plan.version;
        s.expertWeight="校外".equals(expert.category)?plan.externalWeight:plan.internalWeight;
        if ("return".equals(plan.missing) && parsed.stream().anyMatch(v->v[1]==1)) {
            if (StringUtils.isBlank(body.comment)) throw new ServiceException("请在评语说明需要补充的材料");
            total=null;
        }
        if (total==null && redlines.isEmpty() && !"return".equals(plan.missing)) throw new ServiceException("至少评一个维度");
        s.projectId = projectId; s.expertId = expertUserId; s.subs = subsOut.toJSONString();
        s.d1 = dims[0]; s.d2 = dims[1]; s.d3 = dims[2]; s.d4 = dims[3]; s.d5 = dims[4]; s.d6 = dims[5];
        s.total = total; s.deductions = String.join(",", deductions); s.deductionTotal = dedTotal;
        s.redlines = redlines.stream().map(String::valueOf).collect(Collectors.joining(","));
        s.redlineNote = redlineNote;
        s.comment = StringUtils.substring(StringUtils.trimToEmpty(body.comment), 0, 4000);
        scoreMapper.upsert(s);
        ScoreRevision rev = new ScoreRevision();
        rev.projectId = projectId; rev.expertId = expertUserId; rev.snapshot = JSON.toJSONString(s);
        revisionMapper.insert(rev);
        if (!redlines.isEmpty() && !"dq".equals(work.reviewStatus)) projectMapper.updateReviewStatus(projectId, "pending", redlineNote);
        return s;
    }

    public ReviewScore myScore(Long expertUserId, Long projectId) {
        return scoreMapper.selectByProjectExpert(projectId, expertUserId);
    }
}
