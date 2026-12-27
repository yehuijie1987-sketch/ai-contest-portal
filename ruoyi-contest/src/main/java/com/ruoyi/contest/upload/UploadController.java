package com.ruoyi.contest.upload;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.file.FileUtils;

/**
 * 作品文件上传凭证接口
 * /portal/upload/config  上传模式与公开配置（匿名）
 * /portal/upload/sts     OSS 直传临时凭证（需登录，前端 ali-oss 分片断点续传）
 * /portal/upload/policy  OSS PostObject 政策签名（需登录，表单直传）
 * 文件本身由前端直传 OSS，不经应用服务器；本地模式走本控制器专用上传接口。
 */
@RestController
@RequestMapping("/portal/upload")
public class UploadController
{
    @Autowired private OssService ossService;
    @Autowired private com.ruoyi.contest.service.ContestService contest;
    @Autowired private com.ruoyi.contest.service.TeamService teams;

    private void requireEditor() {
        contest.requireSubmissionPeriod();
        var me = contest.requireConfirmed(com.ruoyi.common.utils.SecurityUtils.getUserId());
        teams.ready(me.teamId);
        if (!me.userId.equals(me.leaderId) && teams.rules().edit()==0)
            throw new com.ruoyi.common.exception.ServiceException("仅队长可上传作品");
    }

    @Anonymous
    @GetMapping("/config")
    public AjaxResult config()
    {
        return AjaxResult.success(ossService.publicConfig());
    }

    /** 参赛者本地上传专用入口；后台 /common/upload 保持通用行为不变。 */
    @PostMapping("/local")
    public AjaxResult local(MultipartFile file, HttpServletRequest request)
    {
        requireEditor();
        try
        {
            String fileName = FileUploadUtils.upload(RuoYiConfig.getUploadPath(), file);
            AjaxResult ajax = AjaxResult.success();
            ajax.put("url", serverUrl(request) + fileName);
            ajax.put("fileName", fileName);
            ajax.put("newFileName", FileUtils.getName(fileName));
            ajax.put("originalFilename", file.getOriginalFilename());
            return ajax;
        }
        catch (Exception e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }

    @GetMapping("/sts")
    public AjaxResult sts()
    {
        requireEditor();
        return AjaxResult.success(ossService.sts());
    }

    @GetMapping("/policy")
    public AjaxResult policy()
    {
        requireEditor();
        return AjaxResult.success(ossService.postPolicy());
    }

    private static String serverUrl(HttpServletRequest request)
    {
        StringBuffer url = request.getRequestURL();
        return url.delete(url.length() - request.getRequestURI().length(), url.length())
                .append(request.getContextPath()).toString();
    }
}
