package com.duoc.bank.config;

import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.job.flow.JobExecutionDecider;
import org.springframework.batch.core.step.skip.SkipPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.RetryPolicy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import com.duoc.bank.decider.SkipCountDecider;
import com.duoc.bank.listener.ErrorFileStepListener;
import com.duoc.bank.policy.CustomRetryPolicy;
import com.duoc.bank.policy.CustomSkipPolicy;


@Configuration
public class BatchInfrastructureConfig {

    @Bean
    public ThreadPoolTaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(3);
        executor.setMaxPoolSize(3);
        executor.setQueueCapacity(25);
        executor.setThreadNamePrefix("Batch-Thread-");
        executor.initialize();
        return executor;
    }

    @Bean
    public SkipPolicy customSkipPolicy() {
        return new CustomSkipPolicy();
    }

    @Bean
    public RetryPolicy customRetryPolicy() {
        return new CustomRetryPolicy();
    }

    @Bean
    public StepExecutionListener errorFileStepListener() {
        return new ErrorFileStepListener();
    }

    @Bean
    public JobExecutionDecider skipCountDecider() {
        return new SkipCountDecider();
    }
}
