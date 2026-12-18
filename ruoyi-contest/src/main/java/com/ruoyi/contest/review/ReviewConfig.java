package com.ruoyi.contest.review;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 评审评分配置 · 依据《大赛评分标准》官方文件落地
 * 复刻自专家打分系统 config.js，服务端与前端共用口径
 */
public class ReviewConfig {

    public static class Dim {
        public String name; public int max; public String desc; public String ev;
        public Dim() {} public Dim(String name, int max, String desc, String ev) { this.name = name; this.max = max; this.desc = desc; this.ev = ev; }
    }

    public static final String[] BAND_LABELS = {"优秀", "良好", "合格", "待提高"};
    public static final double[] BAND_FRACS = {0.90, 0.80, 0.60};

    public static final List<Dim> TRACK_A = Arrays.asList(
        new Dim("主题契合与价值引领", 20, "紧扣主题，用具体的人和事表达，不空喊口号；积极向上。", "work"),
        new Dim("创意与艺术表现", 25, "立意新颖，不落套路；表达成熟；有个人风格，不是模型的默认风格。", "work"),
        new Dim("创作过程清晰", 25, "能讲清创意来源、创作过程和关键决策；提示词有章法；有多轮迭代记录；人机分工清楚。", "material"),
        new Dim("完成度与技术质量", 20, "规格达标；无肢体畸变、文字乱码、画面闪烁等明显瑕疵。", "work"),
        new Dim("AI伦理与合规", 10, "如实声明AI工具及用途；素材、字体、音乐、肖像来源合规。", "declare")
    );

    public static final List<Dim> TRACK_B = Arrays.asList(
        new Dim("应用价值与真问题", 30, "痛点真实、有依据；使用者和场景明确；价值可衡量。", "material"),
        new Dim("创新性与技术深度", 20, "有新意；理解所用技术路线；有自己的设计，不是在大模型外面套个壳。", "material"),
        new Dim("完成度与可复现性", 20, "能运行；他人按说明能复现；结果有测试或数据可检验。", "material"),
        new Dim("AI工具运用", 15, "选型有依据；编排和开发有章法；AI辅助编写的代码经过人工审查。", "material"),
        new Dim("展示表达", 10, "说明书规范；演示清楚，能讲清核心功能。", "work"),
        new Dim("AI伦理与合规", 5, "个人和敏感数据已脱敏；数据、模型、代码来源和许可合规。", "declare")
    );

    public static class Deduction { public String key; public String label; public int points;
        public Deduction() {} public Deduction(String k, String l, int p) { key = k; label = l; points = p; } }
    public static final List<Deduction> DEDUCTIONS = Arrays.asList(
        new Deduction("no_declaration", "未作 AI 使用声明 / 声明严重不实", 20),
        new Deduction("no_prompt", "缺少提示词或迭代记录", 3),
        new Deduction("no_doc", "缺少说明文档", 3),
        new Deduction("spec_minor", "规格轻微不符", 2)
    );

    public static final List<String> REDLINES = Arrays.asList(
        "抄袭剽窃", "内容违法违规", "侵犯他人肖像权、声音权益、著作权、隐私权", "数据或结果造假"
    );

    public static List<Dim> dimsOf(String track) { return "B".equalsIgnoreCase(track) ? TRACK_B : TRACK_A; }

    public static int totalMax(String track) { return dimsOf(track).stream().mapToInt(d -> d.max).sum(); }

    public static int deductionPoints(List<String> keys) {
        int sum = 0;
        for (String k : keys) for (Deduction d : DEDUCTIONS) if (d.key.equals(k)) sum += d.points;
        return sum;
    }

    /** 由满分折算四档分数段 */
    public static List<int[]> bandRanges(int max) {
        int ex = (int) Math.round(max * BAND_FRACS[0]);
        int go = (int) Math.round(max * BAND_FRACS[1]);
        int pa = (int) Math.round(max * BAND_FRACS[2]);
        List<int[]> r = new ArrayList<>();
        r.add(new int[]{ex, max}); r.add(new int[]{go, ex - 1}); r.add(new int[]{pa, go - 1}); r.add(new int[]{0, pa - 1});
        return r;
    }
}