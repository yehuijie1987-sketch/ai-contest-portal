package com.ruoyi.contest.controller;

import java.net.InetAddress;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.contest.service.InstanceLifecycleService;
import com.ruoyi.contest.upload.OssService;

/** 负载均衡健康检查：存活与就绪分离，不暴露地址、账号或密钥 */
@RestController
@RequestMapping("/healthz")
public class HealthController {
    @Autowired private DataSource dataSource;
    @Autowired private StringRedisTemplate redis;
    @Autowired private InstanceLifecycleService lifecycle;
    @Autowired private OssService ossService;
    @Autowired private Environment environment;

    @GetMapping("/live")
    public Map<String, Object> live() { return Map.of("status", "UP", "instance", instanceId()); }

    @GetMapping({"/ready", ""})
    public ResponseEntity<Map<String, Object>> ready() {
        Map<String, Object> checks = new LinkedHashMap<>();
        checks.put("acceptingTraffic", lifecycle.acceptingTraffic() ? "UP" : "DOWN");
        checks.put("database", databaseUp() ? "UP" : "DOWN");
        checks.put("redis", redisUp() ? "UP" : "DOWN");
        String voteInitKey = "contest:" + com.ruoyi.contest.tenant.SchoolContext.getSchoolId() + ":" + com.ruoyi.contest.tenant.SchoolContext.getContestId() + ":vote:initialized";
        checks.put("voteState", Boolean.TRUE.equals(redis.hasKey(voteInitKey)) ? "UP" : "DOWN");
        if (Boolean.parseBoolean(environment.getProperty("CONTEST_HA_REQUIRE_OSS", "false"))) {
            checks.put("statelessUpload", "oss".equalsIgnoreCase(ossService.mode()) ? "UP" : "DOWN");
            String secret = environment.getProperty("token.secret", "");
            checks.put("sharedToken", !secret.isBlank() && !"abcdefghijklmnopqrstuvwxyz".equals(secret) ? "UP" : "DOWN");
        }
        boolean up = checks.values().stream().allMatch("UP"::equals);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", up ? "UP" : "DOWN"); body.put("instance", instanceId()); body.put("checks", checks);
        return ResponseEntity.status(up ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    private boolean databaseUp() {
        try (Connection c = dataSource.getConnection()) { return c.isValid(3); }
        catch (Exception e) { return false; }
    }

    private boolean redisUp() {
        try { return "PONG".equalsIgnoreCase(redis.execute((org.springframework.data.redis.core.RedisCallback<String>) c -> c.ping())); }
        catch (Exception e) { return false; }
    }

    private String instanceId() {
        String configured = environment.getProperty("INSTANCE_ID");
        if (configured != null && !configured.isBlank()) return configured;
        try { return InetAddress.getLocalHost().getHostName() + ":" + environment.getProperty("server.port", "8080"); }
        catch (Exception e) { return "contest-" + environment.getProperty("server.port", "8080"); }
    }
}
