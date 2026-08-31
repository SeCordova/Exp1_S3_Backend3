package com.duoc.bank.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.stereotype.Component;

/**
 * Listener del ciclo de vida del Job: registra inicio, termino y un resumen
 * con metricas de cada step (leidos, escritos, omitidos) para evaluar el
 * rendimiento y la calidad de la migracion.
 */
@Component
public class JobCompletionListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(JobCompletionListener.class);

    @Override
    public void beforeJob(JobExecution jobExecution) {
        log.info("Inicio del trabajo batch '{}' con ID: {}",
                jobExecution.getJobInstance().getJobName(), jobExecution.getId());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        long leidos = 0;
        long escritos = 0;
        long omitidos = 0;
        for (StepExecution stepExecution : jobExecution.getStepExecutions()) {
            leidos += stepExecution.getReadCount();
            escritos += stepExecution.getWriteCount();
            omitidos += stepExecution.getSkipCount();
        }
        long duracionMs = java.time.Duration.between(
                jobExecution.getStartTime(), jobExecution.getEndTime()).toMillis();

        log.info("Job '{}' completado con estado {} en {} ms | leidos={} escritos={} omitidos={}",
                jobExecution.getJobInstance().getJobName(), jobExecution.getStatus(),
                duracionMs, leidos, escritos, omitidos);
        log.info("Resumen del Job: {}", jobExecution);
    }
}
