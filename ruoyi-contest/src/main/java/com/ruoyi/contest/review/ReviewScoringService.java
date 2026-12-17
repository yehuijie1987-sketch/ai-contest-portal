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
    @Autowired private ExpertMapper expertMapper;
    @Autowired private ReviewScoreMapper scoreMapper;
    @Autowired private ScoreRevisionMapper revisionMapper;
    @Autowired private ProjectMapper projectMapper;
    @Autowired private ContestService contestService;

    @Transactional
    public ReviewScore submitScore(Long expertUserId, Long projectId, ScoreSubmitRequest body) {
        Expert expert = expertMapper.selectByUserId(expertUserId);
        if (expert == null) throw new ServiceException("您不是评审专家");
        Project work = projectMapper.selectById(projectId);
        if (work == null) throw new ServiceException("作品不存在");
        if (!contestService.stageActive("review")) throw new ServiceException("当前不在专家评审阶段");
        if (expert.groupId == null || !expert.groupId.equals(work.reviewGroupId)) throw new ServiceException("该作品不在您的评审组内");
        if ("dq".equals(work.reviewStatus)) throw new ServiceException("该作品已取消资格");

        List<ReviewConfig.Dim> defs = ReviewConfig.dimsOf(work.track);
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
                so.put("v", null); so.put("miss", true); parsed.add(new double[]{-1, 1});
            } else {
                BigDecimal raw = it == null ? null : it.v;
                if (raw == null) {
                    so.put("v", null); so.put("miss", false); parsed.add(new double[]{-1, 0}); anyEmpty = true;
                } else {
                    double n = raw.doubleValue();
                    if (n < 0 || n > max) throw new ServiceException("「" + defs.get(i).name + "」分数须为 0–" + max);
                    n = Math.round(n * 10) / 10.0;
                    so.put("v", n); so.put("miss", false); parsed.add(new double[]{n, 0}); anyScored = true;
                }
            }
            subsOut.add(so);
        }

        List<Integer> redlines = new ArrayList<>();
        if (body.redlines != null) for (Integer idx : body.redlines) {
            if (idx != null && idx >= 0 && idx < ReviewConfig.REDLINES.size() && !redlines.contains(idx)) redlines.add(idx);
        }
        String redlineNote = StringUtils.substring(StringUtils.trimToEmpty(body.redlineNote), 0, 2000);
        if (!redlines.isEmpty() && StringUtils.isBlank(redlineNote)) throw new ServiceException("勾选红线时必须填写依据");
        if (anyEmpty) {
            if (redlines.isEmpty()) throw new ServiceException("每个评分维度须打分或勾选「材料缺失」");
            if (anyScored) throw new ServiceException("仅标红线时请全部留空，或全部打完");
        }

        BigDecimal[] dims = new BigDecimal[6];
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
            if (ReviewConfig.DEDUCTIONS.stream().anyMatch(x -> x.key.equals(k)) && !deductions.contains(k)) deductions.add(k);
        }
        int dedTotal = ReviewConfig.deductionPoints(deductions);
        BigDecimal total = baseTotal == null ? null : baseTotal.subtract(BigDecimal.valueOf(dedTotal)).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        ReviewScore s = new ReviewScore();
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
