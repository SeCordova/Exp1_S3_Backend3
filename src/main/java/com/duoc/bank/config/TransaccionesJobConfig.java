package com.duoc.bank.config;

import java.io.IOException;

import javax.sql.DataSource;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.flow.JobExecutionDecider;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.skip.SkipPolicy;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.MultiResourceItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.builder.MultiResourceItemReaderBuilder;
import org.springframework.batch.item.support.SynchronizedItemStreamReader;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.retry.RetryPolicy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import com.duoc.bank.listener.ErrorSkipListener;
import com.duoc.bank.listener.JobCompletionListener;
import com.duoc.bank.model.Transaccion;
import com.duoc.bank.processor.TransaccionProcessor;
import com.duoc.bank.tasklet.ResumenTransaccionesTasklet;

/**
 * Job 1: Reporte de Transacciones Diarias.
 * Lee transacciones.csv de las 3 semanas, valida/normaliza con el processor,
 * persiste en la tabla transacciones y genera el resumen diario.
 * Step chunk de 5 registros con 3 hilos, tolerancia a fallos y decider.
 */
@Configuration
public class TransaccionesJobConfig {

    private static final String NOMBRE_JOB = "transaccionesDiariasJob";

    // ---- Reader: CSV legacy de las 3 semanas ----
    // Se envuelve en SynchronizedItemStreamReader para que sea seguro
    // usarlo con el procesamiento paralelo (3 hilos).
    @Bean
    @StepScope
    public SynchronizedItemStreamReader<Transaccion> transaccionReader(
            @Value("${bank.data.dir}") String dataDir) throws IOException {
        Resource[] recursos = new PathMatchingResourcePatternResolver()
                .getResources("file:" + dataDir + "/semana_*/transacciones.csv");

        FlatFileItemReader<Transaccion> delegado = new FlatFileItemReaderBuilder<Transaccion>()
                .name("transaccionCsvReader")
                .linesToSkip(1) // encabezado
                .delimited()
                .names("id", "fecha", "monto", "tipo")
                .targetType(Transaccion.class)
                .build();

        MultiResourceItemReader<Transaccion> multiReader = new MultiResourceItemReaderBuilder<Transaccion>()
                .name("transaccionMultiReader")
                .resources(recursos)
                .delegate(delegado)
                .build();

        SynchronizedItemStreamReader<Transaccion> reader = new SynchronizedItemStreamReader<>();
        reader.setDelegate(multiReader);
        return reader;
    }

    @Bean
    public TransaccionProcessor transaccionProcessor() {
        return new TransaccionProcessor();
    }

    // ---- Writer: tabla transacciones en la BD ----
    @Bean
    public JdbcBatchItemWriter<Transaccion> transaccionWriter(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<Transaccion>()
                .dataSource(dataSource)
                .sql("INSERT INTO transacciones (id, fecha, monto, tipo, anomalia) "
                        + "VALUES (:id, :fecha, :monto, :tipo, :anomalia)")
                .beanMapped()
                .build();
    }

    @Bean
    public SkipListener<Transaccion, Transaccion> transaccionSkipListener(
            @Value("${bank.output.dir}") String outputDir) {
        return new ErrorSkipListener<>(outputDir, NOMBRE_JOB);
    }

    // ---- Step principal: chunk de 5, 3 hilos, tolerante a fallos ----
    @Bean
    public Step transaccionesStep(JobRepository jobRepository,
                                  PlatformTransactionManager transactionManager,
                                  SynchronizedItemStreamReader<Transaccion> transaccionReader,
                                  JdbcBatchItemWriter<Transaccion> transaccionWriter,
                                  SkipPolicy customSkipPolicy,
                                  RetryPolicy customRetryPolicy,
                                  SkipListener<Transaccion, Transaccion> transaccionSkipListener,
                                  StepExecutionListener errorFileStepListener,
                                  ThreadPoolTaskExecutor taskExecutor) {
        return new StepBuilder("transaccionesStep", jobRepository)
                .<Transaccion, Transaccion>chunk(5, transactionManager)
                .reader(transaccionReader)
                .processor(transaccionProcessor())
                .writer(transaccionWriter)
                .faultTolerant()
                .skipPolicy(customSkipPolicy)
                .retryPolicy(customRetryPolicy)
                .listener(transaccionSkipListener)
                .listener(errorFileStepListener)
                .taskExecutor(taskExecutor)
                .build();
    }

    // ---- Step de reporte: resumen diario ----
    @Bean
    public Step resumenTransaccionesStep(JobRepository jobRepository,
                                         PlatformTransactionManager transactionManager,
                                         DataSource dataSource,
                                         @Value("${bank.output.dir}") String outputDir) {
        return new StepBuilder("resumenTransaccionesStep", jobRepository)
                .tasklet(new ResumenTransaccionesTasklet(new JdbcTemplate(dataSource), outputDir),
                        transactionManager)
                .build();
    }

    // ---- Job con decider: RETRY re-ejecuta el step, el resto va al resumen ----
    @Bean
    public Job transaccionesDiariasJob(JobRepository jobRepository,
                                       Step transaccionesStep,
                                       Step resumenTransaccionesStep,
                                       JobExecutionDecider skipCountDecider,
                                       JobCompletionListener jobCompletionListener) {
        return new JobBuilder(NOMBRE_JOB, jobRepository)
                .incrementer(new RunIdIncrementer())
                .listener(jobCompletionListener)
                .start(transaccionesStep)
                .next(skipCountDecider).on("RETRY").to(transaccionesStep)
                .from(skipCountDecider).on("*").to(resumenTransaccionesStep)
                .end()
                .build();
    }
}
