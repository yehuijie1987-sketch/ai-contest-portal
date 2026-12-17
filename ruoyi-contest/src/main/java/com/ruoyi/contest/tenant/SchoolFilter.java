package com.ruoyi.contest.tenant;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.domain.School;
import com.ruoyi.contest.domain.ContestEvent;

/** 按 X-School-Code 或域名首段识别学校；缺省 default 保持单校兼容 */
@Component
public class SchoolFilter extends OncePerRequestFilter {
    @Autowired private SchoolService schoolService;
    @Autowired private ContestEventService contestEventService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String code = request.getHeader("X-School-Code");
            if (code == null || code.isBlank()) code = subdomain(request);
            if (code == null || code.isBlank()) code = "default";
            School school = schoolService.requireSchoolCode(code);
            String contestCode = request.getHeader("X-Contest-Code");
            if (contestCode == null || contestCode.isBlank()) contestCode = "default";
            ContestEvent event = contestEventService.requireContestCode(school.schoolId, contestCode);
            SchoolContext.set(school.schoolId, school.schoolCode, event.contestId, event.contestCode);
            chain.doFilter(request, response);
        } catch (ServiceException e) {
            response.setStatus(400);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":400,\"msg\":\"" + e.getMessage() + "\"}");
        } finally {
            SchoolContext.clear();
        }
    }

    private String subdomain(HttpServletRequest request) {
        String host = request.getServerName();
        if (host == null || host.isBlank() || host.matches("[0-9.]+") || "localhost".equals(host)) return null;
        int dot = host.indexOf('.');
        return dot > 0 ? host.substring(0, dot) : null;
    }
}
