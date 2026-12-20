package com.ruoyi.contest.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SchoolAccountServiceTest {
    @Test
    void schoolScopedLoginNamesAreUniqueAndReadable() {
        assertEquals("s1_20260001",SchoolAccountService.internalName(1L,"20260001"));
        assertEquals("s2_20260001",SchoolAccountService.internalName(2L,"20260001"));
        assertEquals("s1_T1001",SchoolAccountService.internalName(1L,"t1001"));
        assertNotEquals(SchoolAccountService.internalName(1L,"20260001"),SchoolAccountService.internalName(2L,"20260001"));
    }
    @Test
    void longIdentityUsesBoundedStableHash() {
        String value="A".repeat(32);
        String a=SchoolAccountService.internalName(1L,value),b=SchoolAccountService.internalName(1L,value);
        assertEquals(a,b);
        assertTrue(a.length()<=20);
        assertTrue(a.matches("[a-zA-Z0-9_.-]+"));
    }
}
