package com.quvideo.studio.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 任务执行线程池：核心 4、队列 100，队列满时拒绝提交（由受理方标记为调度失败）。
 */
@Configuration
public class TaskExecutorConfig {

    public static final String TASK_WORKER_EXECUTOR = "taskWorkerExecutor";

    @Bean(name = TASK_WORKER_EXECUTOR)
    public ThreadPoolTaskExecutor taskWorkerExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("task-worker-");
        return executor;
    }
}
