package com.ruoyi.contest.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 开启 Spring 定时任务（投票异步落库/票数同步） */
@Configuration
@EnableScheduling
public class ContestScheduleConfig {
}