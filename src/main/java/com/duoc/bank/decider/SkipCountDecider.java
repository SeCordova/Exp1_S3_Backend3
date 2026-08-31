package com.duoc.bank.decider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.job.flow.FlowExecutionStatus;
import org.springframework.batch.core.job.flow.JobExecutionDecider;

/**
 * Decisor de flujo del Job (politica de finalizacion y re-ejecucion):
 * - Si el step fallo y aun no se ha reintentado -> "RETRY" (re-ejecuta el step).
 * - Si el step termino pero con registros omitidos -> "COMPLETED_WITH_SKIPS".
 * - En cualquier otro caso -> "COMPLETED".
 */
public class SkipCountDecider implements JobExecutionDecider {

    private static final Logger log = LoggerFactory.getLogger(SkipCountDecider.class);

    private static final String CLAVE_REINTENTO = "reintentoRealizado";

    @Override
    public FlowExecutionStatus decide(JobExecution jobExecution, StepExecution stepExecution) {
        if (stepExecution == null) {
            return FlowExecutionStatus.COMPLETED;
        }

        boolean fallo = stepExecution.getStatus() == org.springframework.batch.core.BatchStatus.FAILED;
        var contexto = jobExecution.getExecutionContext();

        if (fallo && !contexto.containsKey(CLAVE_REINTENTO)) {
            contexto.put(CLAVE_REINTENTO, true);
            log.warn("Decider - Step '{}' fallo: se re-ejecuta una vez (RETRY)",
                    stepExecution.getStepName());
            return new FlowExecutionStatus("RETRY");
        }

        if (stepExecution.getSkipCount() > 0) {
            log.info("Decider - Step '{}' termino con {} omisiones: COMPLETED_WITH_SKIPS",
                    stepExecution.getStepName(), stepExecution.getSkipCount());
            return new FlowExecutionStatus("COMPLETED_WITH_SKIPS");
        }

        log.info("Decider - Step '{}' termino sin omisiones: COMPLETED", stepExecution.getStepName());
        return FlowExecutionStatus.COMPLETED;
    }
}
