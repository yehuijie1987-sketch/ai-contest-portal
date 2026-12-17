package com.ruoyi.contest.upload;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 作品文件上传凭证接口
 * /portal/upload/config  上传模式与公开配置（匿名）
 * /portal/upload/sts     OSS 直传临时凭证（需登录，前端 ali-oss 分片断点续传）
 * /portal/upload/policy  OSS PostObject 政策签名（需登录，表单直传）
 * 文件本身由前端直传 OSS，不经应用服务器；本地模式走 /common/upload。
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
}
