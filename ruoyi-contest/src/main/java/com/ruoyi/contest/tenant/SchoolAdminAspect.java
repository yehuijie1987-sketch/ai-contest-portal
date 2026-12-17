package com.ruoyi.contest.tenant;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** 管理端写读统一执行学校管理员授权；系统管理员可跨校 */
@Aspect
@Component
public class SchoolAdminAspect {
    @Autowired private SchoolService schoolService;

    @Before("execution(* com.ruoyi.contest.controller.admin..*(..)) || execution(* com.ruoyi.contest.review.controller.ReviewAdminController.*(..))")
    public void checkSchoolAdmin() { schoolService.requireCurrentAdmin(); }
}
