package com.ruoyi.framework.web.filter;

import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 为请求日志和慢请求诊断提供统一关联标识。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter
{
    private static final Logger log = LoggerFactory.getLogger(RequestIdFilter.class);
    private static final long SLOW_REQUEST_MILLIS = 1000L;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException
    {
        String requestId = request.getHeader("X-Request-ID");
        if (requestId == null || !requestId.matches("[A-Za-z0-9._-]{1,64}"))
        {
            requestId = UUID.randomUUID().toString().replace("-", "");
        }
        long start = System.nanoTime();
        MDC.put("requestId", requestId);
        response.setHeader("X-Request-ID", requestId);
        try
        {
            filterChain.doFilter(request, response);
        }
        finally
        {
            long cost = (System.nanoTime() - start) / 1_000_000L;
            response.setHeader("X-Response-Time", cost + "ms");
            if (response.getStatus() >= 500 || cost >= SLOW_REQUEST_MILLIS)
            {
                log.warn("HTTP {} {} status={} cost={}ms requestId={}", request.getMethod(), request.getRequestURI(),
                        response.getStatus(), cost, requestId);
            }
            MDC.remove("requestId");
        }
    }
}
