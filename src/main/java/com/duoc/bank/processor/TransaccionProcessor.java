package com.duoc.bank.processor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;

import com.duoc.bank.exception.InvalidDataException;
import com.duoc.bank.model.Transaccion;
import com.duoc.bank.util.FechaUtils;

/**
 * Valida y transforma las transacciones diarias del legacy:
 * - Normaliza la fecha a yyyy-MM-dd (rechaza formatos desconocidos).
 * - Rechaza montos vacios y tipos distintos de debito/credito.
 * - Marca como anomalia los montos <= 0 (se persisten para el reporte).
 */
public class TransaccionProcessor implements ItemProcessor<Transaccion, Transaccion> {

    private static final Logger log = LoggerFactory.getLogger(TransaccionProcessor.class);

    @Override
    public Transaccion process(Transaccion transaccion) {
        transaccion.setFecha(FechaUtils.normalizar(transaccion.getFecha()));

        if (transaccion.getMonto() == null) {
            throw new InvalidDataException("Monto vacio en transaccion id=" + transaccion.getId());
        }

        String tipo = transaccion.getTipo() == null ? "" : transaccion.getTipo().trim().toLowerCase();
        if (!tipo.equals("debito") && !tipo.equals("credito")) {
            throw new InvalidDataException("Tipo de transaccion invalido: " + transaccion.getTipo());
        }
        transaccion.setTipo(tipo);

        if (transaccion.getMonto() <= 0) {
            log.warn("Anomalia detectada en transaccion id={}: monto={}", transaccion.getId(), transaccion.getMonto());
            transaccion.setAnomalia(true);
        }

        return transaccion;
    }
}
