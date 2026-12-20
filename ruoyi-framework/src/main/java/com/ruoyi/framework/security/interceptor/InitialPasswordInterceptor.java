package com.ruoyi.framework.security.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.ISysConfigService;

/** 初始密码账号在改密前只允许读取登录信息、退出和修改本人密码。 */
@Component
public class InitialPasswordInterceptor implements HandlerInterceptor {
    @Autowired private ISysConfigService configService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        LoginUser loginUser;
        try { loginUser = SecurityUtils.getLoginUser(); }
        catch (Exception e) { return true; }
        if (loginUser == null || loginUser.getUser() == null || loginUser.getUser().getPwdUpdateDate() != null) return true;
        String value = configService.selectConfigByKey("sys.account.initPasswordModify");
        if (!"1".equals(value) && !"true".equalsIgnoreCase(value)) return true;
        String path = request.getRequestURI();
        if (path.equals("/getInfo") || path.equals("/getRouters") || path.equals("/logout")
            || path.equals("/system/user/profile") || path.equals("/system/user/profile/updatePwd")
            || path.startsWith("/system/config/configKey/")) return true;
        throw new ServiceException("首次登录请先修改初始密码");
    }
}
