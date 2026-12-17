package com.ruoyi.web.controller.system;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.framework.web.service.SsoService;

/**
 * 学校统一身份认证（SSO）对接入口
 * /sso/config  下发认证中心配置与登录跳转地址（匿名）
 * /sso/callback 接收学校回调票据/授权码，换取本系统 token（匿名）
 */
@RestController
@RequestMapping("/sso")
public class SsoController
{
    @Autowired private SsoService ssoService;

    @Anonymous
    @GetMapping("/config")
    public AjaxResult config()
    {
        return AjaxResult.success(ssoService.getConfig());
    }

    @Anonymous
    @GetMapping("/callback")
    public AjaxResult callback(@RequestParam Map<String, String> params)
    {
        return AjaxResult.success(ssoService.callback(params));
    }
}
