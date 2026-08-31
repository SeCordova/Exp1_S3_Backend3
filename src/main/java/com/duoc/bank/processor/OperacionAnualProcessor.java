package com.duoc.bank.processor;

import java.text.Normalizer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;

import com.duoc.bank.exception.InvalidDataException;
import com.duoc.bank.model.OperacionAnual;
import com.duoc.bank.util.FechaUtils;

/**
 * Valida y transforma las operaciones anuales del legacy:
 * - Normaliza la fecha a yyyy-MM-dd.
 * - Normaliza el tipo de operacion (elimina tildes: deposito, retiro, compra, pago).
 * - Rechaza montos vacios o no positivos.
 * - Completa descripciones vacias con "SIN DESCRIPCION" para la auditoria.
 */
public class OperacionAnualProcessor implements ItemProcessor<OperacionAnual, OperacionAnual> {

    private static final Logger log = LoggerFactory.getLogger(OperacionAnualProcessor.class);

    @Override
    public OperacionAnual process(OperacionAnual operacion) {
        operacion.setFecha(FechaUtils.normalizar(operacion.getFecha()));

        String transaccion = normalizarTipo(operacion.getTransaccion());
        switch (transaccion) {
            case "deposito", "retiro", "compra", "pago" -> operacion.setTransaccion(transaccion);
            default -> throw new InvalidDataException("Tipo de operacion invalido: "
                    + operacion.getTransaccion());
        }

        if (operacion.getMonto() == null || operacion.getMonto() <= 0) {
            throw new InvalidDataException("Monto invalido en operacion de cuenta "
                    + operacion.getCuentaId() + ": " + operacion.getMonto());
        }

        if (operacion.getDescripcion() == null || operacion.getDescripcion().isBlank()) {
            log.warn("Operacion de cuenta {} sin descripcion: se completa para auditoria",
                    operacion.getCuentaId());
            operacion.setDescripcion("SIN DESCRIPCION");
        } else {
            operacion.setDescripcion(operacion.getDescripcion().trim());
        }

        return operacion;
    }

    /** Minusculas, sin espacios y sin tildes (deposito <- depósito). */
    private String normalizarTipo(String tipo) {
        if (tipo == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(tipo.trim().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes;
    }
}
