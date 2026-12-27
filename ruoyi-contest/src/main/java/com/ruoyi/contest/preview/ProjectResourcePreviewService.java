package com.ruoyi.contest.preview;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.domain.ProjectMaterial;
import com.ruoyi.contest.mapper.ProjectMapper;
import com.ruoyi.contest.mapper.ProjectMaterialMapper;
import com.ruoyi.contest.review.BlindReviewService;
import com.ruoyi.contest.service.ContestService;

/** 作品本地资源受控预览；每次请求均重新读取作品并校验当前身份。 */
@Service
public class ProjectResourcePreviewService {
    private static final String UPLOAD_PREFIX = Constants.RESOURCE_PREFIX + "/upload/";
    private static final Set<String> PUBLIC_STATUSES = Set.of("submitted", "reviewing", "shortlisted", "awarded");
    private static final String EDIT_PERMISSION = "contest:project:edit";
    private static final int BUFFER_SIZE = 8192;

    @Autowired private ProjectMapper projectMapper;
    @Autowired private ProjectMaterialMapper materialMapper;
    @Autowired private ContestService contestService;
    @Autowired private BlindReviewService blindReviewService;

    public ResponseEntity<StreamingResponseBody> preview(Long projectId, String type, String range) {
        Project project = authorize(projectId, true);
        String url = switch (type) {
            case "demo" -> project.demoUrl;
            case "material" -> project.materialUrl;
            case "cover" -> project.coverUrl;
            default -> throw new PreviewException(HttpStatus.BAD_REQUEST, "资源类型仅支持 demo/material/cover");
        };
        return localResponse(url, range);
    }

    /** 过程材料按材料ID定位，并复用其所属作品的实时授权。 */
    public ResponseEntity<StreamingResponseBody> previewMaterial(Long projectId, Long materialId, String range) {
        authorize(projectId, false);
        ProjectMaterial material = materialMapper.selectByProject(projectId).stream()
                .filter(item -> materialId.equals(item.materialId)).findFirst()
                .orElseThrow(() -> new PreviewException(HttpStatus.NOT_FOUND, "过程材料不存在"));
        return localResponse(material.fileUrl, range);
    }

    private Project authorize(Long projectId, boolean allowPublic) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) throw new PreviewException(HttpStatus.NOT_FOUND, "作品不存在");
        if (allowPublic && contestService.worksEnabled()
                && PUBLIC_STATUSES.contains(project.status) && "1".equals(project.shelfStatus)) return project;

        LoginUser loginUser = currentLoginUser();
        if (loginUser == null || loginUser.getUserId() == null) deny();
        Long userId = loginUser.getUserId();
        if (SecurityUtils.isAdmin(userId) || loginUser.getPermissions() != null
                && SecurityUtils.hasPermi(loginUser.getPermissions(), EDIT_PERMISSION)) return project;

        ContestConfirm confirm = contestService.myConfirm(userId);
        if (confirm != null && "0".equals(confirm.confirmStatus) && project.teamId != null
                && project.teamId.equals(confirm.teamId)) return project;

        try {
            blindReviewService.workForExpert(userId, projectId);
            return project;
        } catch (ServiceException e) {
            return deny();
        }
    }

    private static LoginUser currentLoginUser() {
        Authentication authentication = SecurityUtils.getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof LoginUser loginUser)) return null;
        return loginUser;
    }

    private static <T> T deny() {
        throw new PreviewException(HttpStatus.FORBIDDEN, "无权预览该作品资源");
    }

    private ResponseEntity<StreamingResponseBody> localResponse(String url, String range) {
        Path file = resolveLocalFile(url);
        final long fileLength;
        final String contentType;
        try {
            fileLength = Files.size(file);
            String detected = Files.probeContentType(file);
            contentType = detected == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : detected;
        } catch (IOException e) {
            throw new PreviewException(HttpStatus.NOT_FOUND, "本地资源不存在或不可读取");
        }
        ByteRange byteRange = ByteRange.parse(range, fileLength);
        long start = byteRange == null ? 0 : byteRange.start;
        long end = byteRange == null ? Math.max(fileLength - 1, 0) : byteRange.end;
        long contentLength = byteRange == null ? fileLength : end - start + 1;

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
        headers.set(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                .filename(file.getFileName().toString(), java.nio.charset.StandardCharsets.UTF_8).build().toString());
        headers.set(HttpHeaders.CACHE_CONTROL, "private, no-store");
        headers.set(HttpHeaders.PRAGMA, "no-cache");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setContentType(MediaType.parseMediaType(contentType));
        headers.setContentLength(contentLength);
        if (byteRange != null) headers.set(HttpHeaders.CONTENT_RANGE,
                "bytes " + start + "-" + end + "/" + fileLength);

        StreamingResponseBody body = output -> {
            try (InputStream input = Files.newInputStream(file)) {
                input.skipNBytes(start);
                long remaining = contentLength;
                byte[] buffer = new byte[BUFFER_SIZE];
                while (remaining > 0) {
                    int read = input.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                    if (read < 0) break;
                    output.write(buffer, 0, read);
                    remaining -= read;
                }
            }
        };
        return new ResponseEntity<>(body, headers, byteRange == null ? HttpStatus.OK : HttpStatus.PARTIAL_CONTENT);
    }

    private static Path resolveLocalFile(String url) {
        String relative = localRelativePath(url);
        try {
            Path root = Paths.get(RuoYiConfig.getUploadPath()).toAbsolutePath().normalize();
            Path candidate = root.resolve(relative).normalize();
            if (candidate.equals(root) || !candidate.startsWith(root)) invalidPath();
            Path realRoot = root.toRealPath();
            Path realFile = candidate.toRealPath();
            if (!realFile.startsWith(realRoot) || !Files.isRegularFile(realFile) || !Files.isReadable(realFile))
                throw new PreviewException(HttpStatus.NOT_FOUND, "本地资源不存在或不可读取");
            return realFile;
        } catch (IOException | java.nio.file.InvalidPathException e) {
            throw new PreviewException(HttpStatus.NOT_FOUND, "本地资源不存在或不可读取");
        }
    }

    private static String localRelativePath(String url) {
        if (url == null || url.isBlank()) throw new PreviewException(HttpStatus.NOT_FOUND, "作品资源不存在");
        String value = url.trim();
        final URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException e) {
            return invalidPath();
        }
        if (uri.isAbsolute()) {
            String scheme = uri.getScheme();
            if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) unsupportedExternal();
            if (uri.getRawAuthority() == null || uri.getRawQuery() != null || uri.getRawFragment() != null)
                unsupportedExternal();
        } else if (!value.startsWith("/") || uri.getRawAuthority() != null
                || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            unsupportedExternal();
        }
        String rawPath = uri.getRawPath();
        String decodedPath = uri.getPath();
        if (rawPath == null || decodedPath == null || !rawPath.startsWith(UPLOAD_PREFIX)) unsupportedExternal();
        String relative = decodedPath.substring(UPLOAD_PREFIX.length());
        try {
            if (relative.isEmpty() || relative.indexOf('\0') >= 0 || relative.contains("\\")
                    || Paths.get(relative).isAbsolute()) invalidPath();
        } catch (java.nio.file.InvalidPathException e) {
            return invalidPath();
        }
        for (String segment : relative.split("/")) {
            if (".".equals(segment) || "..".equals(segment)) invalidPath();
        }
        return relative;
    }

    private static <T> T invalidPath() {
        throw new PreviewException(HttpStatus.BAD_REQUEST, "本地资源路径不合法");
    }

    private static <T> T unsupportedExternal() {
        throw new PreviewException(HttpStatus.BAD_REQUEST, "仅支持 /profile/upload 下的本地资源，不支持外部 http(s) 资源");
    }

    private record ByteRange(long start, long end) {
        private static ByteRange parse(String header, long fileLength) {
            if (header == null || header.isBlank()) return null;
            String value = header.trim();
            if (!value.startsWith("bytes=")) invalidRange(fileLength);
            String spec = value.substring("bytes=".length());
            if (spec.contains(",") || !spec.matches("(\\d*)-(\\d*)")) invalidRange(fileLength);
            String[] parts = spec.split("-", -1);
            if (fileLength == 0 || parts[0].isEmpty() && parts[1].isEmpty()) invalidRange(fileLength);
            try {
                long start;
                long end;
                if (parts[0].isEmpty()) {
                    long suffix = Long.parseLong(parts[1]);
                    if (suffix == 0) invalidRange(fileLength);
                    start = Math.max(fileLength - suffix, 0);
                    end = fileLength - 1;
                } else {
                    start = Long.parseLong(parts[0]);
                    end = parts[1].isEmpty() ? fileLength - 1 : Long.parseLong(parts[1]);
                    if (start >= fileLength || end < start) invalidRange(fileLength);
                    end = Math.min(end, fileLength - 1);
                }
                return new ByteRange(start, end);
            } catch (NumberFormatException e) {
                return invalidRange(fileLength);
            }
        }

        private static <T> T invalidRange(long fileLength) {
            throw new PreviewException(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE,
                    "仅支持有效的单区间 bytes Range", fileLength);
        }
    }

    static final class PreviewException extends RuntimeException {
        private final HttpStatus status;
        private final Long fileLength;

        private PreviewException(HttpStatus status, String message) {
            this(status, message, null);
        }

        private PreviewException(HttpStatus status, String message, Long fileLength) {
            super(message);
            this.status = status;
            this.fileLength = fileLength;
        }

        HttpStatus status() { return status; }
        Long fileLength() { return fileLength; }
    }
}
