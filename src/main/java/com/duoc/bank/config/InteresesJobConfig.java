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
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.MultiResourceItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.builder.MultiResourceItemReaderBuilder;
import org.springframework.batch.item.support.SynchronizedItemStreamReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.retry.RetryPolicy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import com.duoc.bank.listener.ErrorSkipListener;
import com.duoc.bank.listener.JobCompletionListener;
import com.duoc.bank.model.Cuenta;
import com.duoc.bank.processor.CuentaInteresProcessor;

/**
 * Job 2: Calculo de Intereses Mensuales.
 * Lee intereses.csv de las 3 semanas, valida las cuentas y aplica el
 * interes segun el tipo, actualizando el saldo final en la tabla cuentas.
 * Step chunk de 5 registros con 3 hilos, tolerancia a fallos y decider.
 */
@Configuration
public class InteresesJobConfig {

    private static final String NOMBRE_JOB = "interesesMensualesJob";

    @Bean
    @StepScope
    public SynchronizedItemStreamReader<Cuenta> cuentaReader(
            @Value("${bank.data.dir}") String dataDir) throws IOException {
        Resource[] recursos = new PathMatchingResourcePatternResolver()
                .getResources("file:" + dataDir + "/semana_*/intereses.csv");

        FlatFileItemReader<Cuenta> delegado = new FlatFileItemReaderBuilder<Cuenta>()
                .name("cuentaCsvReader")
                .linesToSkip(1)
                .delimited()
                .names("cuentaId", "nombre", "saldo", "edad", "tipo")
                .targetType(Cuenta.class)
                .build();

        MultiResourceItemReader<Cuenta> multiReader = new MultiResourceItemReaderBuilder<Cuenta>()
                .name("cuentaMultiReader")
                .resources(recursos)
                .delegate(delegado)
                .build();

        // Wrapper thread-safe para el procesamiento paralelo (3 hilos)
        SynchronizedItemStreamReader<Cuenta> reader = new SynchronizedItemStreamReader<>();
        reader.setDelegate(multiReader);
        return reader;
    }

    @Bean
    public CuentaInteresProcessor cuentaInteresProcessor() {
        return new CuentaInteresProcessor();
    }

    @Bean
    public JdbcBatchItemWriter<Cuenta> cuentaWriter(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<Cuenta>()
                .dataSource(dataSource)
                .sql("INSERT INTO cuentas (cuenta_id, nombre, saldo, edad, tipo, saldo_final) "
                        + "VALUES (:cuentaId, :nombre, :saldo, :edad, :tipo, :saldoFinal)")
                .beanMapped()
                .build();
    }

    @Bean
    public SkipListener<Cuenta, Cuenta> cuentaSkipListener(
            @Value("${bank.output.dir}") String outputDir) {
        return new ErrorSkipListener<>(outputDir, NOMBRE_JOB);
    }

    @Bean
    public Step interesesStep(JobRepository jobRepository,
                              PlatformTransactionManager transactionManager,
                              SynchronizedItemStreamReader<Cuenta> cuentaReader,
                              JdbcBatchItemWriter<Cuenta> cuentaWriter,
                              SkipPolicy customSkipPolicy,
                              RetryPolicy customRetryPolicy,
                              SkipListener<Cuenta, Cuenta> cuentaSkipListener,
                              StepExecutionListener errorFileStepListener,
                              ThreadPoolTaskExecutor taskExecutor) {
        return new StepBuilder("interesesStep", jobRepository)
                .<Cuenta, Cuenta>chunk(5, transactionManager)
                .reader(cuentaReader)
                .processor(cuentaInteresProcessor())
                .writer(cuentaWriter)
                .faultTolerant()
                .skipPolicy(customSkipPolicy)
                .retryPolicy(customRetryPolicy)
                .listener(cuentaSkipListener)
                .listener(errorFileStepListener)
                .taskExecutor(taskExecutor)
                .build();
    }

    @Bean
    public Job interesesMensualesJob(JobRepository jobRepository,
                                     Step interesesStep,
                                     JobExecutionDecider skipCountDecider,
                                     JobCompletionListener jobCompletionListener) {
        return new JobBuilder(NOMBRE_JOB, jobRepository)
                .incrementer(new RunIdIncrementer())
                .listener(jobCompletionListener)
                .start(interesesStep)
                .next(skipCountDecider).on("RETRY").to(interesesStep)
                .from(skipCountDecider).on("*").end()
                .end()
                .build();
    }
}
