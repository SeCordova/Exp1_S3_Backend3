package com.duoc.bank.tasklet;

import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Tasklet que genera el resumen diario de transacciones:
 * totales por tipo, monto acumulado y cantidad de anomalias detectadas.
 * El resultado se escribe en output/resumen_transacciones.csv.
 */
public class ResumenTransaccionesTasklet implements Tasklet {

    private static final Logger log = LoggerFactory.getLogger(ResumenTransaccionesTasklet.class);

    private final JdbcTemplate jdbcTemplate;
    private final String outputDir;

    public ResumenTransaccionesTasklet(JdbcTemplate jdbcTemplate, String outputDir) {
        this.jdbcTemplate = jdbcTemplate;
        this.outputDir = outputDir;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext)
            throws Exception {
        List<Map<String, Object>> porTipo = jdbcTemplate.queryForList(
                "SELECT tipo, COUNT(*) AS cantidad, SUM(monto) AS total FROM transacciones GROUP BY tipo");
        Integer anomalias = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transacciones WHERE anomalia = TRUE", Integer.class);
        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transacciones", Integer.class);

        Path archivo = Path.of(outputDir, "resumen_transacciones.csv");
        Files.createDirectories(archivo.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(archivo)) {
            writer.write("tipo,cantidad,monto_total");
            writer.newLine();
            for (Map<String, Object> fila : porTipo) {
                writer.write(fila.get("tipo") + "," + fila.get("cantidad") + "," + fila.get("total"));
                writer.newLine();
            }
            writer.write("ANOMALIAS," + anomalias + ",");
            writer.newLine();
            writer.write("TOTAL_REGISTROS," + total + ",");
            writer.newLine();
        }

        log.info("Resumen de transacciones generado en {}: {} registros, {} anomalias",
                archivo, total, anomalias);
        contribution.incrementReadCount();
        return RepeatStatus.FINISHED;
    }
}
