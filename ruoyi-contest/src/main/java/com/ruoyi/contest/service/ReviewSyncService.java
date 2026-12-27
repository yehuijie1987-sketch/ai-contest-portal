package com.ruoyi.contest.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 评审系统打通：作品定稿后推送到专家评审系统接收端点。
 * 载荷字段对齐评审系统导入表：作品名称/组长学号/评审老师姓名/赛道/演示地址/过程材料链接。
 */
@Service
public class ReviewSyncService {

    private static final Logger log = LoggerFactory.getLogger(ReviewSyncService.class);

    @Autowired
    private ISysConfigService configService;
    @Autowired
    private ProjectMapper projectMapper;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** 同步单个作品；未配置地址时跳过（返回 false 但不算失败） */
    public boolean sync(Project p) {
        String url = configService.selectConfigByKey("contest.review.syncUrl");
        String key = configService.selectConfigByKey("contest.review.syncKey");
        if (url == null || url.isBlank()) {
            return false;
        }
        Map<String, Object> work = new HashMap<>();
        work.put("projectId", p.projectId);
        work.put("shareCode", p.shareCode);
        work.put("workName", p.projectName);
        work.put("leaderName", p.leaderName);
        work.put("leaderNo", p.leaderNo);
        work.put("teacherName", p.teacherName);
        work.put("track", p.track);
        work.put("direction", p.direction);
        work.put("summary", p.summary);
        work.put("demoUrl", p.demoUrl);
        work.put("workUrl", p.workUrl);
        work.put("materialUrl", p.materialUrl);
        Map<String, Object> body = new HashMap<>();
        body.put("key", key);
        body.put("works", new Object[] { work });
        Project upd = new Project();
        upd.projectId = p.projectId;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.toJSONString(body)))
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            boolean ok = resp.statusCode() >= 200 && resp.statusCode() < 300;
            upd.reviewSyncStatus = ok ? "1" : "2";
            if (ok) upd.reviewSyncTime = new Date();
            projectMapper.update(upd);
            if (!ok) log.warn("评审同步失败 projectId={} http={} body={}", p.projectId, resp.statusCode(), resp.body());
            return ok;
        } catch (Exception e) {
            log.warn("评审同步异常 projectId={}: {}", p.projectId, e.getMessage());
            upd.reviewSyncStatus = "2";
            projectMapper.update(upd);
            return false;
        }
    }
}