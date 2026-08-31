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

/**
 * Infraestructura compartida de los jobs batch:
 * - ThreadPoolTaskExecutor con 3 hilos para el procesamiento paralelo.
 * - Politicas personalizadas de omision (skip) y reintento (retry).
 * - Listener de step y decider de flujo comunes a los 3 jobs.
 */
@Configuration
public class BatchInfrastructureConfig {

    /**
     * TaskExecutor para el escalamiento: 3 hilos de ejecucion paralela
     * (requisito de la actividad), con cola acotada para no saturar memoria.
     */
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
