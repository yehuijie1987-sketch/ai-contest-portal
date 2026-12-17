package com.ruoyi.contest.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.domain.Vote;
import com.ruoyi.contest.domain.ContestEvent;
import com.ruoyi.contest.mapper.ContestEventMapper;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.mapper.VoteMapper;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 大众投票：数据库同步落票作为事实源，Redis 提供跨实例去重、额度、计数与排行榜。
 * 不使用进程内队列，投票与撤回不会因多实例消费乱序而互相覆盖。
 * 冷启动由单实例重建 Redis；已有初始化标记的滚动重启不回放旧数据库状态。
 */
@Service
public class VoteService {

    private static final Logger log = LoggerFactory.getLogger(VoteService.class);
    private String p() { return "contest:" + com.ruoyi.contest.tenant.SchoolContext.getSchoolId() + ":" + com.ruoyi.contest.tenant.SchoolContext.getContestId() + ":"; }
    private String initKey() { return p() + "vote:initialized"; }
    private String rebuildLock() { return p() + "vote:rebuild:lock"; }
    private String syncLock() { return p() + "vote:sync:lock"; }

    @Autowired private StringRedisTemplate redis;
    @Autowired private VoteMapper voteMapper;
    @Autowired private ProjectMapper projectMapper;
    @Autowired private ContestService contestService;
    @Autowired private ISysConfigService configService;
    @Autowired private ContestEventMapper contestEventMapper;

    private int intConfig(String key, int def) {
        String v = configService.selectConfigByKey(key);
        try { return StringUtils.isNotBlank(v) ? Integer.parseInt(v.trim()) : def; }
        catch (NumberFormatException e) { return def; }
    }

    /** 投票：Redis 跨实例原子去重/限额，数据库同步落票后再更新作品计数 */
    public Map<String, Object> vote(Long uid, Long pid, String ip, String deviceId) {
        ensureReady();
        if (!contestService.stageActive("vote")) throw new ServiceException("当前不在投票阶段");
        contestService.requireConfirmed(uid);
        ensureVotable(pid);

        String setKey = p() + "vote:u:" + uid + ":set";
        String totalKey = p() + "vote:u:" + uid + ":total";
        String dailyKey = p() + "vote:u:" + uid + ":d:" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String lastKey = p() + "vote:u:" + uid + ":last";
        int interval = intConfig("contest.vote.intervalSeconds", 3);
        String intervalToken = UUID.randomUUID().toString();
        boolean intervalSet = false;
        boolean added = false, totalInc = false, dailyInc = false, persisted = false;
        try {
            if (interval > 0) {
                intervalSet = Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(lastKey, intervalToken, Duration.ofSeconds(interval)));
                if (!intervalSet) throw new ServiceException("操作太快，请稍后再试");
            }
            added = redis.opsForSet().add(setKey, String.valueOf(pid)) > 0;
            if (!added) throw new ServiceException("您已为该作品投过票");

            int totalLimit = intConfig("contest.vote.totalLimit", 10);
            int dailyLimit = intConfig("contest.vote.dailyLimit", 5);
            Long total = redis.opsForValue().increment(totalKey); totalInc = true;
            if (total != null && total == 1L) redis.expire(totalKey, Duration.ofDays(60));
            if (total != null && total > totalLimit) throw new ServiceException("已达总票数上限（" + totalLimit + " 票）");
            Long daily = redis.opsForValue().increment(dailyKey); dailyInc = true;
            if (daily != null && daily == 1L) redis.expire(dailyKey, Duration.ofDays(2));
            if (daily != null && daily > dailyLimit) throw new ServiceException("今日票数已用完（每天 " + dailyLimit + " 票）");

            Vote v = new Vote();
            v.projectId = pid; v.userId = uid; v.ip = ip; v.deviceId = deviceId; v.voteTime = new Date();
            voteMapper.upsert(v);
            persisted = true;

            Long count;
            try {
                count = redis.opsForValue().increment(p() + "vote:count:" + pid);
                redis.opsForZSet().incrementScore(p() + "vote:rank", String.valueOf(pid), 1);
            } catch (RuntimeException e) {
                // 数据库已落票，不能用异常引导用户重试；返回数据库事实并等待重建/对账
                log.error("投票已落库但 Redis 计数更新失败 uid={} pid={}: {}", uid, pid, e.getMessage());
                count = voteMapper.countByProject(pid);
            }
            try { projectMapper.updateVoteCount(pid, count); }
            catch (RuntimeException e) { log.error("投票已落库但作品冗余票数更新失败 pid={}: {}", pid, e.getMessage()); }
            Map<String, Object> r = new HashMap<>();
            r.put("voteCount", count); r.put("totalUsed", total); r.put("dailyUsed", daily);
            return r;
        } catch (RuntimeException e) {
            if (!persisted) {
                if (added) redis.opsForSet().remove(setKey, String.valueOf(pid));
                if (dailyInc) decrIfPresent(dailyKey);
                if (totalInc) decrIfPresent(totalKey);
                if (intervalSet) clearIntervalOwner(lastKey, intervalToken);
            }
            throw e;
        }
    }

    /** 作品上下架/状态变更后立即使可投缓存失效 */
    public void evictVotableCache(Long pid) { redis.delete(p() + "proj:ok:" + pid); }

    /** 撤回投票：数据库同步撤回，Redis 跨实例计数回退 */
    public void revoke(Long uid, Long pid) {
        ensureReady();
        String setKey = p() + "vote:u:" + uid + ":set";
        Long removed = redis.opsForSet().remove(setKey, String.valueOf(pid));
        if (removed == null || removed == 0L) throw new ServiceException("您未给该作品投票");
        try {
            Vote original = voteMapper.selectByUserProject(uid, pid);
            if (original == null) throw new ServiceException("投票记录不存在，请稍后重试");
            voteMapper.revoke(uid, pid);
            decrIfPresent(p() + "vote:count:" + pid);
            redis.opsForZSet().incrementScore(p() + "vote:rank", String.valueOf(pid), -1);
            redis.opsForZSet().removeRangeByScore(p() + "vote:rank", Double.NEGATIVE_INFINITY, 0);
            decrIfPresent(p() + "vote:u:" + uid + ":total");
            decrIfPresent(p() + "vote:u:" + uid + ":d:" + dayOf(original.voteTime));
            redis.delete(p() + "vote:u:" + uid + ":last");
            projectMapper.updateVoteCount(pid, countOf(pid));
        } catch (RuntimeException e) {
            redis.opsForSet().add(setKey, String.valueOf(pid));
            throw e;
        }
    }

    /** 管理员批量删除投票记录：物理删除 + Redis 计数回退（仅有效票回退计数） */
    @org.springframework.transaction.annotation.Transactional
    public void adminDelete(List<Vote> votes) {
        ensureReady();
        Long[] ids = votes.stream().map(v -> v.voteId).toArray(Long[]::new);
        for (Vote v : votes) {
            if (!"0".equals(v.status)) continue;
            redis.opsForSet().remove(p() + "vote:u:" + v.userId + ":set", String.valueOf(v.projectId));
            decrIfPresent(p() + "vote:count:" + v.projectId);
            redis.opsForZSet().incrementScore(p() + "vote:rank", String.valueOf(v.projectId), -1);
            decrIfPresent(p() + "vote:u:" + v.userId + ":total");
            decrIfPresent(p() + "vote:u:" + v.userId + ":d:" + dayOf(v.voteTime));
        }
        redis.opsForZSet().removeRangeByScore(p() + "vote:rank", Double.NEGATIVE_INFINITY, 0);
        voteMapper.deleteByIds(ids);
        for (Vote v : votes) projectMapper.updateVoteCount(v.projectId, countOf(v.projectId));
    }

    /** 清退某作品全部投票（DB + Redis），作品删除时级联调用 */
    public void purgeProject(Long pid) {
        ensureReady();
        for (Vote v : voteMapper.selectValidByProject(pid)) {
            redis.opsForSet().remove(p() + "vote:u:" + v.userId + ":set", String.valueOf(pid));
            decrIfPresent(p() + "vote:u:" + v.userId + ":total");
            decrIfPresent(p() + "vote:u:" + v.userId + ":d:" + dayOf(v.voteTime));
        }
        redis.delete(p() + "vote:count:" + pid);
        redis.opsForZSet().remove(p() + "vote:rank", String.valueOf(pid));
        redis.delete(p() + "proj:ok:" + pid);
        voteMapper.deleteByProject(pid);
    }

    private void decrIfPresent(String key) {
        if (Boolean.TRUE.equals(redis.hasKey(key))) {
            Long v = redis.opsForValue().decrement(key);
            if (v != null && v < 0) redis.opsForValue().set(key, "0");
        }
    }

    private void clearIntervalOwner(String key, String token) {
        if (token.equals(redis.opsForValue().get(key))) redis.delete(key);
    }

    /** 我的投票状态 */
    public Map<String, Object> myStatus(Long uid) {
        ensureReady();
        Map<String, Object> r = new HashMap<>();
        r.put("totalLimit", intConfig("contest.vote.totalLimit", 10));
        r.put("dailyLimit", intConfig("contest.vote.dailyLimit", 5));
        String total = redis.opsForValue().get(p() + "vote:u:" + uid + ":total");
        String daily = redis.opsForValue().get(p() + "vote:u:" + uid + ":d:" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE));
        r.put("totalUsed", total == null ? 0 : Integer.parseInt(total));
        r.put("dailyUsed", daily == null ? 0 : Integer.parseInt(daily));
        Set<String> voted = redis.opsForSet().members(p() + "vote:u:" + uid + ":set");
        r.put("votedProjectIds", voted == null ? List.of() : voted.stream().map(Long::valueOf).toList());
        r.put("voteStageActive", contestService.stageActive("vote"));
        return r;
    }

    /** 排行榜（Redis ZSET，TopN） */
    public List<Map<String, Object>> ranking(int topN) {
        Set<ZSetOperations.TypedTuple<String>> tuples = redis.opsForZSet().reverseRangeWithScores(p() + "vote:rank", 0, topN - 1);
        List<Map<String, Object>> result = new ArrayList<>();
        if (tuples == null || tuples.isEmpty()) return result;
        List<Long> ids = new ArrayList<>();
        Map<Long, Double> scores = new LinkedHashMap<>();
        for (ZSetOperations.TypedTuple<String> t : tuples) {
            Long id = Long.valueOf(t.getValue()); ids.add(id); scores.put(id, t.getScore());
        }
        Map<Long, Project> projects = new HashMap<>();
        for (Project p : projectMapper.selectByIds(ids)) projects.put(p.projectId, p);
        int rank = 1;
        for (Long id : ids) {
            Project p = projects.get(id); if (p == null) continue;
            Map<String, Object> row = new HashMap<>();
            row.put("rank", rank++); row.put("projectId", p.projectId); row.put("projectName", p.projectName);
            row.put("leaderName", p.leaderName); row.put("track", p.track); row.put("coverUrl", p.coverUrl);
            row.put("shareCode", p.shareCode); row.put("voteCount", scores.get(id).longValue()); result.add(row);
        }
        return result;
    }

    public long countOf(Long pid) {
        String c = redis.opsForValue().get(p() + "vote:count:" + pid);
        return c == null ? voteMapper.countByProject(pid) : Long.parseLong(c);
    }

    private void ensureVotable(Long pid) {
        String key = p() + "proj:ok:" + pid;
        String ok = redis.opsForValue().get(key);
        if ("1".equals(ok)) return;
        if ("0".equals(ok)) throw new ServiceException("作品不存在或不可投票");
        Project p = projectMapper.selectById(pid);
        boolean votable = p != null && "1".equals(p.shelfStatus)
                && List.of("submitted", "reviewing", "shortlisted", "awarded").contains(p.status);
        redis.opsForValue().set(key, votable ? "1" : "0", Duration.ofHours(1));
        if (!votable) throw new ServiceException("作品不存在或不可投票");
    }

    private void ensureReady() {
        if (!Boolean.TRUE.equals(redis.hasKey(initKey())) || Boolean.TRUE.equals(redis.hasKey(rebuildLock())))
            throw new ServiceException("投票数据正在初始化，请稍后重试");
    }

    /** 每30秒按赛事同步排行榜到作品表；每赛事独立分布式锁避免多实例重复写入 */
    @Scheduled(fixedDelay = 30_000)
    public void syncCounts() {
        for (ContestEvent event : contestEventMapper.selectAll()) {
            com.ruoyi.contest.tenant.SchoolContext.set(event.schoolId, String.valueOf(event.schoolId), event.contestId, event.contestCode);
            String token = UUID.randomUUID().toString();
            try {
                if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(syncLock(), token, Duration.ofSeconds(25)))) continue;
                try {
                    Set<ZSetOperations.TypedTuple<String>> tuples = redis.opsForZSet().reverseRangeWithScores(p() + "vote:rank", 0, 9999);
                    if (tuples == null) continue;
                    for (ZSetOperations.TypedTuple<String> t : tuples) {
                        try { projectMapper.updateVoteCount(Long.valueOf(t.getValue()), t.getScore().longValue()); }
                        catch (Exception e) { log.warn("票数同步失败 contest={} pid={}: {}", event.contestId, t.getValue(), e.getMessage()); }
                    }
                } finally { clearIntervalOwner(syncLock(), token); }
            } finally { com.ruoyi.contest.tenant.SchoolContext.clear(); }
        }
    }

    /** 冷启动逐赛事重建；正常滚动重启跳过，避免旧数据库覆盖在线 Redis 状态 */
    @EventListener(ApplicationReadyEvent.class)
    public void rebuild() {
        for (ContestEvent event : contestEventMapper.selectAll()) {
            com.ruoyi.contest.tenant.SchoolContext.set(event.schoolId, String.valueOf(event.schoolId), event.contestId, event.contestCode);
            String token = UUID.randomUUID().toString();
            try {
                if (Boolean.TRUE.equals(redis.hasKey(initKey()))) continue;
                if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(rebuildLock(), token, Duration.ofMinutes(5)))) continue;
                try {
                    if (Boolean.TRUE.equals(redis.hasKey(initKey()))) continue;
                    clearVoteState();
                    List<Vote> valid = voteMapper.selectAllValid();
                    Map<Long, Long> projectCounts = new HashMap<>();
                    Map<Long, Long> totals = new HashMap<>();
                    Map<String, Long> dailies = new HashMap<>();
                    Map<Long, Long> latest = new HashMap<>();
                    for (Vote v : valid) {
                        redis.opsForSet().add(p() + "vote:u:" + v.userId + ":set", String.valueOf(v.projectId));
                        projectCounts.merge(v.projectId, 1L, Long::sum);
                        totals.merge(v.userId, 1L, Long::sum);
                        dailies.merge(p() + "vote:u:" + v.userId + ":d:" + dayOf(v.voteTime), 1L, Long::sum);
                        if (v.voteTime != null) latest.merge(v.userId, v.voteTime.getTime(), Math::max);
                    }
                    totals.forEach((uid, n) -> redis.opsForValue().set(p() + "vote:u:" + uid + ":total", String.valueOf(n), Duration.ofDays(60)));
                    dailies.forEach((dk, n) -> redis.opsForValue().set(dk, String.valueOf(n), Duration.ofDays(2)));
                    latest.forEach((uid, ts) -> redis.opsForValue().set(p() + "vote:u:" + uid + ":last", String.valueOf(ts), Duration.ofSeconds(intConfig("contest.vote.intervalSeconds", 3))));
                    for (Map<String, Object> row : projectMapper.selectVoteCounts()) {
                        Long pid = ((Number) row.get("project_id")).longValue();
                        long count = projectCounts.getOrDefault(pid, 0L);
                        redis.opsForValue().set(p() + "vote:count:" + pid, String.valueOf(count));
                        redis.opsForZSet().add(p() + "vote:rank", String.valueOf(pid), count);
                        projectMapper.updateVoteCount(pid, count);
                    }
                    redis.opsForZSet().removeRangeByScore(p() + "vote:rank", Double.NEGATIVE_INFINITY, 0);
                    redis.opsForValue().set(initKey(), "1");
                    log.info("投票 Redis 冷启动重建完成 contest={}，有效票 {} 条", event.contestId, valid.size());
                } catch (Exception e) {
                    log.error("投票 Redis 重建失败 contest={}，未标记初始化完成: {}", event.contestId, e.getMessage());
                } finally { clearIntervalOwner(rebuildLock(), token); }
            } finally { com.ruoyi.contest.tenant.SchoolContext.clear(); }
        }
    }

    private void clearVoteState() {
        for (String pattern : List.of(p() + "vote:u:*", p() + "vote:count:*")) {
            Set<String> keys = redis.keys(pattern);
            if (keys != null && !keys.isEmpty()) redis.delete(keys);
        }
        redis.delete(p() + "vote:rank");
    }

    private String dayOf(Date date) {
        LocalDate d = date == null ? LocalDate.now() : date.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        return d.format(DateTimeFormatter.BASIC_ISO_DATE);
    }
}
