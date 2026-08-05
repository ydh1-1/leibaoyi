package com.ruoyi.system.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * 雷暴调度配置。
 * <p>为雷暴模块启用 Spring 定时调度，并配置独立线程池，
 * 避免多个 @Scheduled 任务（模拟 tick、WebSocket 快照、票据清理、数据治理）抢占默认单线程调度器。</p>
 */
@Configuration
@EnableScheduling
public class ThunderSchedulingConfig
{
    @Bean
    public ThreadPoolTaskScheduler thunderTaskScheduler()
    {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(4);
        scheduler.setThreadNamePrefix("thunder-sched-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(30);
        scheduler.initialize();
        return scheduler;
    }
}
