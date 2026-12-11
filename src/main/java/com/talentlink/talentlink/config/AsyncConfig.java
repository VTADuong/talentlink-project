package com.talentlink.talentlink.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Cấu hình xử lý bất đồng bộ (@EnableAsync) cho tác vụ gửi email qua Spring Mail & MailHog (Task T4E7AC0):
 * Tách riêng ThreadPoolTaskExecutor "mailTaskExecutor" để việc gửi email SMTP không làm chậm request HTTP chính.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String MAIL_EXECUTOR_BEAN = "mailTaskExecutor";

    @Bean(name = MAIL_EXECUTOR_BEAN)
    public Executor mailTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("talentlink-mail-");
        executor.initialize();
        return executor;
    }
}
