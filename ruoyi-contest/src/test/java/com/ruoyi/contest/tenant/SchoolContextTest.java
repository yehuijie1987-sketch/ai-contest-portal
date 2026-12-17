package com.ruoyi.contest.tenant;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SchoolContextTest {
    @AfterEach void clear() { SchoolContext.clear(); }

    @Test
    void defaultTenantIsBackwardCompatible() {
        assertEquals(1L, SchoolContext.getSchoolId());
        assertEquals(1L, SchoolContext.getContestId());
        assertEquals("default", SchoolContext.getSchoolCode());
        assertEquals("default", SchoolContext.getContestCode());
    }

    @Test
    void tenantIsSetAndClearedPerRequest() {
        SchoolContext.set(2L, "school-b", 3L, "contest-b");
        assertEquals(2L, SchoolContext.getSchoolId());
        assertEquals(3L, SchoolContext.getContestId());
        assertEquals("school-b", SchoolContext.getSchoolCode());
        assertEquals("contest-b", SchoolContext.getContestCode());
        SchoolContext.clear();
        assertEquals(1L, SchoolContext.getSchoolId());
        assertEquals(1L, SchoolContext.getContestId());
    }
}
