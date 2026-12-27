package com.ruoyi.contest.preview;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.domain.ProjectMaterial;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.mapper.ProjectMaterialMapper;
import com.ruoyi.contest.preview.ProjectResourcePreviewService.PreviewException;
import com.ruoyi.contest.review.BlindReviewService;
import com.ruoyi.contest.service.ContestService;

@ExtendWith(MockitoExtension.class)
class ProjectResourcePreviewServiceTest {
    @Mock private ProjectMapper projectMapper;
    @Mock private ProjectMaterialMapper materialMapper;
    @Mock private ContestService contestService;
    @Mock private BlindReviewService blindReviewService;
    @InjectMocks private ProjectResourcePreviewService service;

    @org.junit.jupiter.api.io.TempDir Path tempDir;
    private Path uploadDir;
    private String previousProfile;

    @BeforeEach
    void setUp() throws Exception {
        previousProfile = RuoYiConfig.getProfile();
        uploadDir = tempDir.resolve("upload");
        Files.createDirectories(uploadDir);
        new RuoYiConfig().setProfile(tempDir.toString());
        lenient().when(contestService.worksEnabled()).thenReturn(true);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        new RuoYiConfig().setProfile(previousProfile);
    }

    @ParameterizedTest
    @ValueSource(strings = {"submitted", "reviewing", "shortlisted", "awarded"})
    void anonymousCanPreviewEveryPublicStatus(String status) throws Exception {
        Project project = publicProject();
        project.status = status;
        when(projectMapper.selectById(1L)).thenReturn(project);
        resource("demo.mp4", "public");

        ResponseEntity<StreamingResponseBody> response = service.preview(1L, "demo", null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("public", body(response));
        assertEquals("bytes", response.getHeaders().getFirst(HttpHeaders.ACCEPT_RANGES));
        assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).startsWith("inline"));
        verify(contestService).worksEnabled();
        verifyNoMoreInteractions(contestService);
        verifyNoInteractions(blindReviewService);
    }

    @Test
    void anonymousCannotPreviewUnpublishedOrOffShelfProject() {
        Project project = publicProject();
        project.status = "draft";
        when(projectMapper.selectById(1L)).thenReturn(project);
        assertError(HttpStatus.FORBIDDEN, () -> service.preview(1L, "demo", null));

        project.status = "submitted";
        project.shelfStatus = "0";
        assertError(HttpStatus.FORBIDDEN, () -> service.preview(1L, "demo", null));
    }

    @Test
    void disabledPlazaAlsoBlocksAnonymousMediaPreview() {
        when(contestService.worksEnabled()).thenReturn(false);
        when(projectMapper.selectById(1L)).thenReturn(publicProject());
        assertError(HttpStatus.FORBIDDEN, () -> service.preview(1L, "demo", null));
    }

    @Test
    void activeTeamMemberCanPreviewPrivateProject() throws Exception {
        Project project = privateProject();
        when(projectMapper.selectById(1L)).thenReturn(project);
        resource("demo.mp4", "team");
        login(7L, Set.of());
        ContestConfirm confirm = new ContestConfirm();
        confirm.userId = 7L;
        confirm.teamId = 3L;
        confirm.confirmStatus = "0";
        when(contestService.myConfirm(7L)).thenReturn(confirm);

        assertEquals("team", body(service.preview(1L, "demo", null)));
        verifyNoInteractions(blindReviewService);
    }

    @Test
    void operatorPermissionCanPreviewPrivateProject() throws Exception {
        when(projectMapper.selectById(1L)).thenReturn(privateProject());
        resource("demo.mp4", "operator");
        login(7L, Set.of("contest:project:edit"));

        assertEquals("operator", body(service.preview(1L, "demo", null)));
        verify(contestService).worksEnabled();
        verifyNoMoreInteractions(contestService);
        verifyNoInteractions(blindReviewService);
    }

    @Test
    void administratorCanPreviewPrivateProject() throws Exception {
        when(projectMapper.selectById(1L)).thenReturn(privateProject());
        resource("demo.mp4", "admin");
        login(1L, Set.of());

        assertEquals("admin", body(service.preview(1L, "demo", null)));
        verify(contestService).worksEnabled();
        verifyNoMoreInteractions(contestService);
        verifyNoInteractions(blindReviewService);
    }

    @Test
    void assignedExpertWithoutConflictCanPreviewPrivateProject() throws Exception {
        when(projectMapper.selectById(1L)).thenReturn(privateProject());
        resource("demo.mp4", "expert");
        login(9L, Set.of());

        assertEquals("expert", body(service.preview(1L, "demo", null)));
        verify(blindReviewService).workForExpert(9L, 1L);
    }

    @Test
    void conflictedOrUnassignedExpertCannotPreviewPrivateProject() {
        when(projectMapper.selectById(1L)).thenReturn(privateProject());
        login(9L, Set.of());
        doThrow(new ServiceException("指导教师须回避")).when(blindReviewService).workForExpert(9L, 1L);

        assertError(HttpStatus.FORBIDDEN, () -> service.preview(1L, "demo", null));
    }

    @Test
    void unrelatedLoggedInUserCannotPreviewPrivateProject() {
        when(projectMapper.selectById(1L)).thenReturn(privateProject());
        login(7L, Set.of());
        doThrow(new ServiceException("您不是评审专家")).when(blindReviewService).workForExpert(7L, 1L);

        assertError(HttpStatus.FORBIDDEN, () -> service.preview(1L, "demo", null));
    }

    @Test
    void everyRequestReloadsProjectAndRechecksAuthorization() throws Exception {
        Project published = publicProject();
        Project withdrawn = privateProject();
        when(projectMapper.selectById(1L)).thenReturn(published, withdrawn);
        resource("demo.mp4", "changing");

        assertEquals(HttpStatus.OK, service.preview(1L, "demo", null).getStatusCode());
        assertError(HttpStatus.FORBIDDEN, () -> service.preview(1L, "demo", null));
        verify(projectMapper, times(2)).selectById(1L);
    }

    @Test
    void localAbsoluteHttpUrlIsResolvedAsLocalUploadWithoutProxying() throws Exception {
        Project project = publicProject();
        project.demoUrl = "http://localhost:8080/profile/upload/demo.mp4";
        when(projectMapper.selectById(1L)).thenReturn(project);
        resource("demo.mp4", "local");

        assertEquals("local", body(service.preview(1L, "demo", null)));
    }

    @Test
    void externalHttpResourceIsExplicitlyRejected() {
        Project project = publicProject();
        project.demoUrl = "https://example.com/video.mp4";
        when(projectMapper.selectById(1L)).thenReturn(project);

        PreviewException error = assertError(HttpStatus.BAD_REQUEST, () -> service.preview(1L, "demo", null));
        assertTrue(error.getMessage().contains("不支持外部 http(s) 资源"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/profile/upload/../secret.mp4",
            "/profile/upload/%2e%2e/secret.mp4",
            "/profile/upload/2026/%2e%2e/%2e%2e/secret.mp4",
            "/profile/upload/..%2fsecret.mp4"
    })
    void traversalAndEncodedTraversalAreRejected(String url) {
        Project project = publicProject();
        project.demoUrl = url;
        when(projectMapper.selectById(1L)).thenReturn(project);

        assertError(HttpStatus.BAD_REQUEST, () -> service.preview(1L, "demo", null));
    }

    @Test
    void symlinkCannotEscapeUploadDirectory() throws Exception {
        Project project = publicProject();
        project.demoUrl = "/profile/upload/link.mp4";
        when(projectMapper.selectById(1L)).thenReturn(project);
        Path secret = tempDir.resolve("secret.mp4");
        Files.writeString(secret, "secret");
        Files.createSymbolicLink(uploadDir.resolve("link.mp4"), secret);

        assertError(HttpStatus.NOT_FOUND, () -> service.preview(1L, "demo", null));
    }

    @Test
    void singleRangeReturns206AndExactBytes() throws Exception {
        when(projectMapper.selectById(1L)).thenReturn(publicProject());
        resource("demo.mp4", "0123456789");

        ResponseEntity<StreamingResponseBody> response = service.preview(1L, "demo", "bytes=2-5");

        assertEquals(HttpStatus.PARTIAL_CONTENT, response.getStatusCode());
        assertEquals("2345", body(response));
        assertEquals("bytes 2-5/10", response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE));
        assertEquals(4L, response.getHeaders().getContentLength());
    }

    @Test
    void suffixAndOpenEndedRangesAreSupported() throws Exception {
        when(projectMapper.selectById(1L)).thenReturn(publicProject());
        resource("demo.mp4", "0123456789");

        assertEquals("789", body(service.preview(1L, "demo", "bytes=-3")));
        ResponseEntity<StreamingResponseBody> openEnded = service.preview(1L, "demo", "bytes=8-");
        assertEquals("89", body(openEnded));
        assertEquals("bytes 8-9/10", openEnded.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"bytes=0-1,4-5", "bytes=20-", "bytes=3-1", "items=0-1", "bytes=-"})
    void invalidOrMultipleRangesReturn416WithFileLength(String range) throws Exception {
        when(projectMapper.selectById(1L)).thenReturn(publicProject());
        resource("demo.mp4", "0123456789");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.RANGE, range);
        ProjectResourcePreviewController controller = new ProjectResourcePreviewController();
        ReflectionTestUtils.setField(controller, "previewService", service);

        ResponseEntity<?> response = controller.preview(1L, "demo", request);

        assertEquals(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE, response.getStatusCode());
        assertEquals("bytes */10", response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE));
    }

    @Test
    void processMaterialRequiresAuthorizedRoleEvenForPublicProject() throws Exception {
        when(projectMapper.selectById(1L)).thenReturn(publicProject());
        ProjectMaterial material = new ProjectMaterial();
        material.materialId = 8L;
        material.projectId = 1L;
        material.fileUrl = "/profile/upload/material.pdf";
        when(materialMapper.selectByProject(1L)).thenReturn(List.of(material));
        resource("material.pdf", "material");

        assertError(HttpStatus.FORBIDDEN, () -> service.previewMaterial(1L, 8L, null));

        login(7L, Set.of());
        ContestConfirm confirm = new ContestConfirm();
        confirm.userId = 7L;
        confirm.teamId = 3L;
        confirm.confirmStatus = "0";
        when(contestService.myConfirm(7L)).thenReturn(confirm);
        assertEquals("material", body(service.previewMaterial(1L, 8L, null)));
        assertError(HttpStatus.NOT_FOUND, () -> service.previewMaterial(1L, 9L, null));
    }

    @Test
    void invalidResourceTypeIsRejected() {
        when(projectMapper.selectById(1L)).thenReturn(publicProject());
        assertError(HttpStatus.BAD_REQUEST, () -> service.preview(1L, "other", null));
    }

    private Project publicProject() {
        Project project = new Project();
        project.projectId = 1L;
        project.teamId = 3L;
        project.status = "submitted";
        project.shelfStatus = "1";
        project.demoUrl = "/profile/upload/demo.mp4";
        return project;
    }

    private Project privateProject() {
        Project project = publicProject();
        project.status = "draft";
        project.shelfStatus = "0";
        return project;
    }

    private void resource(String name, String content) throws Exception {
        Files.writeString(uploadDir.resolve(name), content, StandardCharsets.UTF_8);
    }

    private void login(Long userId, Set<String> permissions) {
        LoginUser loginUser = new LoginUser(userId, null, new SysUser(userId), permissions);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of()));
    }

    private static String body(ResponseEntity<StreamingResponseBody> response) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        response.getBody().writeTo(output);
        return output.toString(StandardCharsets.UTF_8);
    }

    private static PreviewException assertError(HttpStatus status, Executable action) {
        PreviewException error = assertThrows(PreviewException.class, action);
        assertEquals(status, error.status());
        return error;
    }
}
