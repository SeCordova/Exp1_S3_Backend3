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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.retry.RetryPolicy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import com.duoc.bank.listener.ErrorSkipListener;
import com.duoc.bank.listener.JobCompletionListener;
import com.duoc.bank.model.OperacionAnual;
import com.duoc.bank.processor.OperacionAnualProcessor;
import com.duoc.bank.tasklet.EstadoCuentaTasklet;

/**
 * Job 3: Generacion de Estados de Cuenta Anuales.
 * Lee cuentas_anuales.csv de las 3 semanas, valida/normaliza las operaciones,
 * las persiste en operaciones_anuales y compila el informe anual por cuenta
 * para auditorias. Step chunk de 5 registros con 3 hilos y tolerancia a fallos.
 */
@Configuration
public class EstadosCuentaJobConfig {

    private static final String NOMBRE_JOB = "estadosCuentaAnualesJob";

    @Bean
    @StepScope
    public SynchronizedItemStreamReader<OperacionAnual> operacionAnualReader(
            @Value("${bank.data.dir}") String dataDir) throws IOException {
        Resource[] recursos = new PathMatchingResourcePatternResolver()
                .getResources("file:" + dataDir + "/semana_*/cuentas_anuales.csv");

        FlatFileItemReader<OperacionAnual> delegado = new FlatFileItemReaderBuilder<OperacionAnual>()
                .name("operacionAnualCsvReader")
                .linesToSkip(1)
                .delimited()
                .names("cuentaId", "fecha", "transaccion", "monto", "descripcion")
                .targetType(OperacionAnual.class)
                .build();

        MultiResourceItemReader<OperacionAnual> multiReader = new MultiResourceItemReaderBuilder<OperacionAnual>()
                .name("operacionAnualMultiReader")
                .resources(recursos)
                .delegate(delegado)
                .build();

        // Wrapper thread-safe para el procesamiento paralelo (3 hilos)
        SynchronizedItemStreamReader<OperacionAnual> reader = new SynchronizedItemStreamReader<>();
        reader.setDelegate(multiReader);
        return reader;
    }

    @Bean
    public OperacionAnualProcessor operacionAnualProcessor() {
        return new OperacionAnualProcessor();
    }

    @Bean
    public JdbcBatchItemWriter<OperacionAnual> operacionAnualWriter(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<OperacionAnual>()
                .dataSource(dataSource)
                .sql("INSERT INTO operaciones_anuales (cuenta_id, fecha, transaccion, monto, descripcion) "
                        + "VALUES (:cuentaId, :fecha, :transaccion, :monto, :descripcion)")
                .beanMapped()
                .build();
    }

    @Bean
    public SkipListener<OperacionAnual, OperacionAnual> operacionAnualSkipListener(
            @Value("${bank.output.dir}") String outputDir) {
        return new ErrorSkipListener<>(outputDir, NOMBRE_JOB);
    }

    @Bean
    public Step operacionesAnualesStep(JobRepository jobRepository,
                                       PlatformTransactionManager transactionManager,
                                       SynchronizedItemStreamReader<OperacionAnual> operacionAnualReader,
                                       JdbcBatchItemWriter<OperacionAnual> operacionAnualWriter,
                                       SkipPolicy customSkipPolicy,
                                       RetryPolicy customRetryPolicy,
                                       SkipListener<OperacionAnual, OperacionAnual> operacionAnualSkipListener,
                                       StepExecutionListener errorFileStepListener,
                                       ThreadPoolTaskExecutor taskExecutor) {
        return new StepBuilder("operacionesAnualesStep", jobRepository)
                .<OperacionAnual, OperacionAnual>chunk(5, transactionManager)
                .reader(operacionAnualReader)
                .processor(operacionAnualProcessor())
                .writer(operacionAnualWriter)
                .faultTolerant()
                .skipPolicy(customSkipPolicy)
                .retryPolicy(customRetryPolicy)
                .listener(operacionAnualSkipListener)
                .listener(errorFileStepListener)
                .taskExecutor(taskExecutor)
                .build();
    }

    // ---- Step de reporte: informe anual por cuenta para auditorias ----
    @Bean
    public Step estadoCuentaStep(JobRepository jobRepository,
                                 PlatformTransactionManager transactionManager,
                                 DataSource dataSource,
                                 @Value("${bank.output.dir}") String outputDir) {
        return new StepBuilder("estadoCuentaStep", jobRepository)
                .tasklet(new EstadoCuentaTasklet(new JdbcTemplate(dataSource), outputDir),
                        transactionManager)
                .build();
    }

    @Bean
    public Job estadosCuentaAnualesJob(JobRepository jobRepository,
                                       Step operacionesAnualesStep,
                                       Step estadoCuentaStep,
                                       JobExecutionDecider skipCountDecider,
                                       JobCompletionListener jobCompletionListener) {
        return new JobBuilder(NOMBRE_JOB, jobRepository)
                .incrementer(new RunIdIncrementer())
                .listener(jobCompletionListener)
                .start(operacionesAnualesStep)
                .next(skipCountDecider).on("RETRY").to(operacionesAnualesStep)
                .from(skipCountDecider).on("*").to(estadoCuentaStep)
                .end()
                .build();
    }
}
