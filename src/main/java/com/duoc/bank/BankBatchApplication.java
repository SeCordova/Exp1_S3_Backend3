package com.duoc.bank;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

/**
 * Aplicacion principal: lanza secuencialmente los 3 jobs de migracion
 * del sistema legacy del Banco XYZ:
 * 1. Reporte de transacciones diarias.
 * 2. Calculo de intereses mensuales.
 * 3. Generacion de estados de cuenta anuales.
 */
@SpringBootApplication
public class BankBatchApplication {

    private static final Logger log = LoggerFactory.getLogger(BankBatchApplication.class);

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(BankBatchApplication.class, args);
        System.exit(SpringApplication.exit(context));
    }

    @Bean
    public CommandLineRunner jobRunner(JobLauncher jobLauncher,
                                       @Qualifier("transaccionesDiariasJob") Job transaccionesJob,
                                       @Qualifier("interesesMensualesJob") Job interesesJob,
                                       @Qualifier("estadosCuentaAnualesJob") Job estadosCuentaJob) {
        return args -> {
            Job[] jobs = {transaccionesJob, interesesJob, estadosCuentaJob};
            for (Job job : jobs) {
                JobParameters parametros = new JobParametersBuilder()
                        .addLong("time", System.currentTimeMillis())
                        .toJobParameters();
                JobExecution ejecucion = jobLauncher.run(job, parametros);
                log.info(">>> Job '{}' finalizo con estado: {}",
                        job.getName(), ejecucion.getStatus());
            }
        };
    }
}
