package com.ruoyi.contest.preview;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.contest.preview.ProjectResourcePreviewService.PreviewException;

/** 作品资源受控预览入口；匿名放行仅表示可进入控制器，实际权限由服务逐次校验。 */
@Anonymous
@RestController
@RequestMapping("/portal/works")
public class ProjectResourcePreviewController {
    @Autowired private ProjectResourcePreviewService previewService;

    @GetMapping("/{projectId}/resource/{type}")
    public ResponseEntity<?> preview(@PathVariable Long projectId, @PathVariable String type,
            HttpServletRequest request) {
        try {
            return previewService.preview(projectId, type, request.getHeader(HttpHeaders.RANGE));
        } catch (PreviewException e) {
            return error(e);
        }
    }

    @GetMapping("/{projectId}/material/{materialId}/resource")
    public ResponseEntity<?> previewMaterial(@PathVariable Long projectId, @PathVariable Long materialId,
            HttpServletRequest request) {
        try {
            return previewService.previewMaterial(projectId, materialId, request.getHeader(HttpHeaders.RANGE));
        } catch (PreviewException e) {
            return error(e);
        }
    }

    private static ResponseEntity<AjaxResult> error(PreviewException e) {
        ResponseEntity.BodyBuilder response = ResponseEntity.status(e.status())
                .contentType(MediaType.APPLICATION_JSON);
        if (e.fileLength() != null) response.header(HttpHeaders.CONTENT_RANGE, "bytes */" + e.fileLength());
        return response.body(AjaxResult.error(e.status().value(), e.getMessage()));
    }
}
