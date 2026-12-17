package com.ruoyi.contest.service;

import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.stereotype.Service;
import jakarta.annotation.PreDestroy;

/** 实例流量状态：收到停机信号后立即拒绝就绪探测，给负载均衡摘流时间 */
@Service
public class InstanceLifecycleService {
    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);

    @PreDestroy
    public void beginShutdown() { shuttingDown.set(true); }

    public boolean acceptingTraffic() { return !shuttingDown.get(); }
}
