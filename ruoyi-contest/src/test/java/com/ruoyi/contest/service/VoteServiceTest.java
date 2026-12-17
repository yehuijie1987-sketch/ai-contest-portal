package com.ruoyi.contest.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ZSetOperations;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.domain.Vote;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.mapper.VoteMapper;
import com.ruoyi.system.service.ISysConfigService;

@ExtendWith(MockitoExtension.class)
class VoteServiceTest {
    @Mock private StringRedisTemplate redis;
    @Mock private VoteMapper voteMapper;
    @Mock private ProjectMapper projectMapper;
    @Mock private ContestService contestService;
    @Mock private ISysConfigService configService;
    @Mock private ValueOperations<String, String> valueOps;
    @Mock private SetOperations<String, String> setOps;
    @Mock private ZSetOperations<String, String> zSetOps;
    @InjectMocks private VoteService service;

    @BeforeEach
    void setUp() {
        lenient().when(redis.opsForValue()).thenReturn(valueOps);
        lenient().when(redis.opsForSet()).thenReturn(setOps);
        lenient().when(redis.opsForZSet()).thenReturn(zSetOps);
        lenient().when(redis.hasKey(anyString())).thenAnswer(inv -> !"contest:1:1:vote:rebuild:lock".equals(inv.getArgument(0)));
        lenient().when(valueOps.get("contest:1:1:proj:ok:1")).thenReturn("1");
        lenient().when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        lenient().when(valueOps.increment(anyString())).thenReturn(1L);
        lenient().when(configService.selectConfigByKey(anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            if ("contest.vote.intervalSeconds".equals(key)) return "3";
            if ("contest.vote.totalLimit".equals(key)) return "10";
            if ("contest.vote.dailyLimit".equals(key)) return "5";
            return null;
        });
    }

    @Test
    void votePersistsSynchronouslyBeforeReturning() {
        when(setOps.add(anyString(), anyString())).thenReturn(1L);
        when(contestService.stageActive("vote")).thenReturn(true);

        var result = service.vote(9L, 1L, "127.0.0.1", "device");

        assertEquals(1L, result.get("voteCount"));
        verify(voteMapper).upsert(any(Vote.class));
        verify(projectMapper).updateVoteCount(1L, 1L);
    }

    @Test
    void duplicateVoteNeverWritesDatabase() {
        when(setOps.add(anyString(), anyString())).thenReturn(0L);
        when(contestService.stageActive("vote")).thenReturn(true);
        assertThrows(ServiceException.class, () -> service.vote(9L, 1L, null, null));
        verify(voteMapper, never()).upsert(any(Vote.class));
    }

    @Test
    void rejectedQuotaRollsBackRedisCounterAndVoteSet() {
        when(setOps.add(anyString(), anyString())).thenReturn(1L);
        when(contestService.stageActive("vote")).thenReturn(true);
        when(valueOps.increment("contest:1:1:vote:u:9:total")).thenReturn(11L);

        assertThrows(ServiceException.class, () -> service.vote(9L, 1L, null, null));

        verify(valueOps).decrement("contest:1:1:vote:u:9:total");
        verify(setOps).remove("contest:1:1:vote:u:9:set", "1");
        verify(voteMapper, never()).upsert(any(Vote.class));
    }

    @Test
    void revokePersistsSynchronouslyAndRollsBackCounters() {
        when(setOps.remove(anyString(), anyString())).thenReturn(1L);
        Vote original = new Vote(); original.voteTime = new java.util.Date();
        when(voteMapper.selectByUserProject(9L, 1L)).thenReturn(original);
        when(valueOps.decrement(anyString())).thenReturn(0L);

        service.revoke(9L, 1L);

        verify(voteMapper).revoke(9L, 1L);
        verify(valueOps).decrement("contest:1:1:vote:u:9:total");
        verify(zSetOps).incrementScore("contest:1:1:vote:rank", "1", -1);
    }
}
