package com.ruoyi.contest.upload;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.anyString;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.ruoyi.contest.tenant.SchoolContext;
import com.ruoyi.system.service.ISysConfigService;

@ExtendWith(MockitoExtension.class)
class OssServiceTest {
    @Mock private ISysConfigService configService;
    @InjectMocks private OssService service;

    @AfterEach void clear() { SchoolContext.clear(); }

    @Test
    void uploadDirectoryContainsSchoolAndContest() {
        SchoolContext.set(2L, "school-b", 3L, "contest-b");
        lenient().when(configService.selectConfigByKey(anyString())).thenAnswer(inv -> "contest.oss.dir".equals(inv.getArgument(0)) ? "contest/" : null);
        var config = service.publicConfig();
        assertEquals("contest/school-b/contest-b/", config.get("dir"));
    }
}
