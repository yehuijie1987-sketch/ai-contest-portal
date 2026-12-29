package com.ruoyi.framework.web.filter;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class RequestIdFilterTest
{
    @Test
    void shouldPropagateRequestIdAndClearMdc() throws Exception
    {
        RequestIdFilter filter = new RequestIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/portal/home");
        request.addHeader("X-Request-ID", "test-request-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals("test-request-1", response.getHeader("X-Request-ID"));
        assertNotNull(response.getHeader("X-Response-Time"));
        assertNull(MDC.get("requestId"));
    }

    @Test
    void shouldGenerateRequestIdForInvalidInput() throws Exception
    {
        RequestIdFilter filter = new RequestIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/portal/home");
        request.addHeader("X-Request-ID", "invalid request id");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertNotNull(response.getHeader("X-Request-ID"));
        assertNotNull(response.getHeader("X-Response-Time"));
        assertNull(MDC.get("requestId"));
    }
}
