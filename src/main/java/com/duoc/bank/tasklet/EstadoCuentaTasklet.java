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
 * Tasklet que compila los datos anuales por cuenta y genera el informe
 * detallado para auditorias en output/estado_cuenta_anual.csv:
 * por cada cuenta, operaciones totales y montos por tipo de operacion.
 */
public class EstadoCuentaTasklet implements Tasklet {

    private static final Logger log = LoggerFactory.getLogger(EstadoCuentaTasklet.class);

    private final JdbcTemplate jdbcTemplate;
    private final String outputDir;

    public EstadoCuentaTasklet(JdbcTemplate jdbcTemplate, String outputDir) {
        this.jdbcTemplate = jdbcTemplate;
        this.outputDir = outputDir;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext)
            throws Exception {
        List<Map<String, Object>> cuentas = jdbcTemplate.queryForList("""
                SELECT cuenta_id,
                       COUNT(*) AS operaciones,
                       SUM(CASE WHEN transaccion = 'deposito' THEN monto ELSE 0 END) AS depositos,
                       SUM(CASE WHEN transaccion = 'retiro'   THEN monto ELSE 0 END) AS retiros,
                       SUM(CASE WHEN transaccion = 'compra'   THEN monto ELSE 0 END) AS compras,
                       SUM(CASE WHEN transaccion = 'pago'     THEN monto ELSE 0 END) AS pagos
                FROM operaciones_anuales
                GROUP BY cuenta_id
                ORDER BY cuenta_id
                """);

        Path archivo = Path.of(outputDir, "estado_cuenta_anual.csv");
        Files.createDirectories(archivo.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(archivo)) {
            writer.write("cuenta_id,operaciones,total_depositos,total_retiros,total_compras,total_pagos,monto_neto");
            writer.newLine();
            for (Map<String, Object> fila : cuentas) {
                double depositos = ((Number) fila.get("depositos")).doubleValue();
                double retiros = ((Number) fila.get("retiros")).doubleValue();
                double compras = ((Number) fila.get("compras")).doubleValue();
                double pagos = ((Number) fila.get("pagos")).doubleValue();
                double neto = depositos - retiros - compras - pagos;
                writer.write(fila.get("cuenta_id") + "," + fila.get("operaciones") + ","
                        + depositos + "," + retiros + "," + compras + "," + pagos + "," + neto);
                writer.newLine();
            }
        }

        log.info("Estado de cuenta anual generado en {}: {} cuentas informadas",
                archivo, cuentas.size());
        contribution.incrementReadCount();
        return RepeatStatus.FINISHED;
    }
}
