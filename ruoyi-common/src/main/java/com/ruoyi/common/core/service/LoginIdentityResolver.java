package com.ruoyi.common.core.service;

/** 由业务模块将本校学号/工号解析为内部登录账号；无映射时保持原账号登录。 */
public interface LoginIdentityResolver {
    String resolve(String username);
}
