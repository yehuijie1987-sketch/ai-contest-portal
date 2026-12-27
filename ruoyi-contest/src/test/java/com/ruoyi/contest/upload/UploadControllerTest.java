package com.ruoyi.contest.upload;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.service.ContestService;
import com.ruoyi.contest.service.TeamService;

@ExtendWith(MockitoExtension.class)
class UploadControllerTest {
    @Mock private OssService ossService;
    @Mock private ContestService contest;
    @Mock private TeamService teams;
    @InjectMocks private UploadController controller;

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "demo.mp4", "video/mp4", new byte[] {1});
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @Test
    void localUploadAllowsEligibleLeaderDuringSubmission() {
        ContestConfirm me = confirm(7L, 7L);
        when(contest.requireConfirmed(7L)).thenReturn(me);
        try (var security = mockStatic(SecurityUtils.class);
                var config = mockStatic(RuoYiConfig.class);
                var uploads = mockStatic(FileUploadUtils.class)) {
            security.when(SecurityUtils::getUserId).thenReturn(7L);
            config.when(RuoYiConfig::getUploadPath).thenReturn("/tmp/profile/upload");
            uploads.when(() -> FileUploadUtils.upload("/tmp/profile/upload", file))
                    .thenReturn("/profile/upload/2026/12/27/demo.mp4");
            request.setRequestURI("/portal/upload/local");

            AjaxResult result = controller.local(file, request);

            assertEquals(200, result.get(AjaxResult.CODE_TAG));
            assertEquals("http://localhost/profile/upload/2026/12/27/demo.mp4", result.get("url"));
            verify(teams).ready(3L);
        }
    }

    @Test
    void localUploadRejectsClosedSubmissionBeforeWriting() {
        doThrow(new ServiceException("当前不在投稿时段")).when(contest).requireSubmissionPeriod();
        try (var security = mockStatic(SecurityUtils.class);
                var uploads = mockStatic(FileUploadUtils.class)) {
            security.when(SecurityUtils::getUserId).thenReturn(7L);
            assertThrows(ServiceException.class, () -> controller.local(file, request));
            uploads.verifyNoInteractions();
            verify(contest, never()).requireConfirmed(anyLong());
        }
    }

    @Test
    void localUploadRejectsUnconfirmedParticipant() {
        when(contest.requireConfirmed(7L)).thenThrow(new ServiceException("请先确认参赛"));
        try (var security = mockStatic(SecurityUtils.class);
                var uploads = mockStatic(FileUploadUtils.class)) {
            security.when(SecurityUtils::getUserId).thenReturn(7L);
            assertThrows(ServiceException.class, () -> controller.local(file, request));
            uploads.verifyNoInteractions();
            verify(teams, never()).ready(anyLong());
        }
    }

    @Test
    void localUploadRejectsMemberWhenOnlyLeaderMayEdit() {
        when(contest.requireConfirmed(7L)).thenReturn(confirm(7L, 8L));
        when(teams.rules()).thenReturn(new TeamService.Rules(1, 5, 1, 0));
        try (var security = mockStatic(SecurityUtils.class);
                var uploads = mockStatic(FileUploadUtils.class)) {
            security.when(SecurityUtils::getUserId).thenReturn(7L);
            assertThrows(ServiceException.class, () -> controller.local(file, request));
            uploads.verifyNoInteractions();
        }
    }

    private ContestConfirm confirm(Long userId, Long leaderId) {
        ContestConfirm me = new ContestConfirm();
        me.userId = userId;
        me.leaderId = leaderId;
        me.teamId = 3L;
        me.confirmStatus = "0";
        return me;
    }
}
