package com.duoc.bank.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;

/**
 * Listener de Step: registra el inicio y termino de cada step con sus
 * metricas, permitiendo trazar en consola el comportamiento del
 * procesamiento (util junto al monitoreo de hilos del sistema operativo).
 */
public class ErrorFileStepListener implements StepExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(ErrorFileStepListener.class);

    @Override
    public void beforeStep(StepExecution stepExecution) {
        log.info("Abre el seguimiento de errores al inicio del step '{}'",
                stepExecution.getStepName());
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        log.info("Cierra el seguimiento de errores al final del step '{}' | leidos={} escritos={} omitidos={}",
                stepExecution.getStepName(), stepExecution.getReadCount(),
                stepExecution.getWriteCount(), stepExecution.getSkipCount());
        return stepExecution.getExitStatus();
    }
}
