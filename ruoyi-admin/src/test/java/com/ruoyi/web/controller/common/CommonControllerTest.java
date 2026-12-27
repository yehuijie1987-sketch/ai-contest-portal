package com.ruoyi.web.controller.common;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CommonControllerTest {
    @ParameterizedTest
    @ValueSource(strings = {
            "/profile/upload/2026/12/27/private.pdf",
            "http://localhost:8080/profile/upload/2026/12/27/private.pdf",
            "https://contest.example/profile/upload/demo.mp4?x=1",
            "//contest.example/profile/upload/demo.mp4"
    })
    void everyUrlFormOfContestUploadIsBlocked(String resource) throws Exception {
        assertTrue(isContestUploadResource(resource));
    }

    @Test
    void unrelatedResourcesRemainOutsideContestBlock() throws Exception {
        assertFalse(isContestUploadResource("/profile/avatar/default.png"));
        assertFalse(isContestUploadResource("https://example.com/video.mp4"));
        assertFalse(isContestUploadResource(null));
    }

    private static boolean isContestUploadResource(String resource) throws Exception {
        Method method = CommonController.class.getDeclaredMethod("isContestUploadResource", String.class);
        method.setAccessible(true);
        return (boolean) method.invoke(null, resource);
    }
}
