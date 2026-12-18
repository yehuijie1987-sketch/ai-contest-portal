package com.ruoyi.contest.review;

import java.util.*;
import java.math.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.review.domain.ReviewScore;
import com.ruoyi.contest.review.ReviewConfig.*;

public class ReviewPlan {
    public String title, trackName;
    public int version, reviewers=3, minimum=3, precision=1, spread=15;
    public boolean blind=true, avoid=true, manual, requireComment, enabled=true;
    public String method="average", missing="zero";
    public int internalWeight=1, externalWeight=1, votePercent, voteCap=100;
    public List<Dim> dimensions=new ArrayList<>();
    public List<Deduction> deductions=ReviewConfig.DEDUCTIONS.stream().map(d->new Deduction(d.key,d.label,d.points)).toList();
    public List<String> redlines=ReviewConfig.REDLINES;
    public List<String> bandLabels=List.of(ReviewConfig.BAND_LABELS);
    public List<Integer> thresholds=List.of(90,80,60);

    public static ReviewPlan defaultPlan(String track) {
        ReviewPlan p=new ReviewPlan();
        p.title="B".equals(track) ? "AI 应用创新" : "AI 创意作品";
        p.trackName="B".equals(track) ? "自由创作" : "课程作品";
        p.dimensions=ReviewConfig.dimsOf(track);
        return p;
    }

    private static ReviewPlan preset(String title,String[] labels,int[] points) {
        ReviewPlan p=new ReviewPlan();
        p.title=p.trackName=title;
        for (int i=0;i<labels.length;i++) {
            String[] pair=labels[i].split("：");
            p.dimensions.add(new Dim(pair[0],points[i],pair[1],i==0?"work":"material"));
        }
        return p;
    }

    public static List<ReviewPlan> presets() {
        return List.of(defaultPlan("A"),defaultPlan("B"),
            preset("AI 教学创新",new String[]{"教学目标：目标与学情匹配","教学设计：人机协作与课堂活动","学习成效：有可验证的学习证据","推广价值：资源可复用","伦理合规：保护学生数据"},new int[]{20,30,25,15,10}),
            preset("AI 科研创新",new String[]{"研究问题：问题明确且有意义","方法创新：模型与方法选择合理","实验验证：基线、对照与误差分析","可复现性：数据和流程完整","科研诚信：来源与授权明确"},new int[]{20,25,30,15,10}),
            preset("通用创新大赛",new String[]{"创新性：方案差异化与原创性","实际价值：需求与受益群体明确","完成度：核心功能可验证","可行性：成本与实施路径","展示表达：演示清晰准确"},new int[]{25,25,25,15,10}));
    }

    private static void check(boolean ok,String message) {
        if (!ok) throw new ServiceException(message);
    }
    private static boolean text(String s,int limit) { return s!=null && !s.isBlank() && s.length()<=limit; }

    public void validate() {
        check(text(title,80)&&text(trackName,40),"请填写方案与赛道名称");
        check(dimensions!=null && !dimensions.isEmpty() && dimensions.size()<=30,"请设置 1 至 30 个评分维度");
        int sum=0;
        Set<String> names=new HashSet<>();
        for (Dim d:dimensions) {
            check(d!=null && text(d.name,60) && names.add(d.name.trim()) && d.max>0 && d.max<=100
                && d.ev!=null && Set.of("work","material","declare").contains(d.ev),"维度名称须唯一，满分应为正整数，需选择评审依据");
            sum+=d.max;
        }
        check(sum==100,"评分维度总分必须等于100");
        check(bandLabels!=null && bandLabels.size()==4 && bandLabels.stream().allMatch(x->text(x,20)) && thresholds!=null && thresholds.size()==3,"请设置四个评分档次");
        int previous=101;
        for (Integer t:thresholds) {
            check(t!=null && t>0 && t<previous,"档次下限百分比须从高到低排列");
            previous=t;
        }
        check(deductions!=null && deductions.size()<=15 && redlines!=null && redlines.size()<=20 && redlines.stream().allMatch(x->text(x,120)),"请检查扣分和否决项");
        for (int i=0;i<deductions.size();i++) {
            Deduction d=deductions.get(i);
            check(d!=null && text(d.label,100) && d.points>0 && d.points<=100,"扣分项须有名称和有效分值");
            d.key="d"+i;
        }
        check(reviewers>=1 && reviewers<=50 && minimum>=1 && minimum<=reviewers,"最低有效评分数不能超过专家人数");
        check(precision>=0 && precision<=2 && spread>=1 && spread<=100,"请检查评分精度或分差阈值");
        check(method!=null && Set.of("average","trim","weighted").contains(method) && missing!=null && Set.of("zero","scale","return").contains(missing),"计分方式或缺失规则无效");
        check(!"trim".equals(method) || minimum>=5,"去掉最高最低分至少需要5份有效评分");
        check(internalWeight>0 && externalWeight>0 && internalWeight<=100 && externalWeight<=100,"专家权重应在1至100之间");
        check(votePercent>=0 && votePercent<=100 && voteCap>0,"请检查票数折算规则");
    }

    public BigDecimal result(List<ReviewScore> scores,long votes) {
        var valid=scores.stream().filter(s->s.total!=null).sorted(Comparator.comparing(s->s.total)).toList();
        if (valid.size()<minimum) return null;
        if ("trim".equals(method)) valid=valid.subList(1,valid.size()-1);
        BigDecimal sum=BigDecimal.ZERO;
        long weights=0;
        for (ReviewScore score:valid) {
            int weight="weighted".equals(method)?score.expertWeight:1;
            sum=sum.add(score.total.multiply(BigDecimal.valueOf(weight)));
            weights+=weight;
        }
        BigDecimal expert=sum.multiply(BigDecimal.valueOf(100-votePercent)).divide(BigDecimal.valueOf(weights*100),12,RoundingMode.HALF_UP);
        BigDecimal popular=BigDecimal.valueOf(Math.min(votes,voteCap)*votePercent).divide(BigDecimal.valueOf(voteCap),12,RoundingMode.HALF_UP);
        return expert.add(popular).setScale(2,RoundingMode.HALF_UP);
    }
}
