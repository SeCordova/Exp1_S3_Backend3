package com.duoc.bank.processor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;

import com.duoc.bank.exception.InvalidDataException;
import com.duoc.bank.model.Cuenta;

/**
 * Valida las cuentas del legacy y aplica el interes mensual:
 * - ahorro:   +2% sobre el saldo (abono al cliente)
 * - prestamo: +5% sobre el saldo (costo de la deuda)
 * - hipoteca: +4% sobre el saldo (costo de la deuda)
 * Rechaza registros con saldo vacio/no positivo, edad fuera de 18-99,
 * nombre desconocido o tipo de cuenta invalido.
 */
public class CuentaInteresProcessor implements ItemProcessor<Cuenta, Cuenta> {

    private static final Logger log = LoggerFactory.getLogger(CuentaInteresProcessor.class);

    private static final double TASA_AHORRO = 0.02;
    private static final double TASA_PRESTAMO = 0.05;
    private static final double TASA_HIPOTECA = 0.04;

    @Override
    public Cuenta process(Cuenta cuenta) {
        String tipo = cuenta.getTipo() == null ? "" : cuenta.getTipo().trim().toLowerCase();

        if (cuenta.getNombre() == null || cuenta.getNombre().isBlank()
                || cuenta.getNombre().trim().equalsIgnoreCase("Unknown")) {
            throw new InvalidDataException("Nombre invalido para cuenta " + cuenta.getCuentaId());
        }
        if (cuenta.getSaldo() == null || cuenta.getSaldo() <= 0) {
            throw new InvalidDataException("Saldo invalido para cuenta " + cuenta.getCuentaId()
                    + ": " + cuenta.getSaldo());
        }
        if (cuenta.getEdad() == null || cuenta.getEdad() < 18 || cuenta.getEdad() > 99) {
            throw new InvalidDataException("Edad invalida para cuenta " + cuenta.getCuentaId()
                    + ": " + cuenta.getEdad());
        }

        double tasa;
        switch (tipo) {
            case "ahorro" -> tasa = TASA_AHORRO;
            case "prestamo" -> tasa = TASA_PRESTAMO;
            case "hipoteca" -> tasa = TASA_HIPOTECA;
            default -> throw new InvalidDataException("Tipo de cuenta invalido: " + cuenta.getTipo());
        }
        cuenta.setTipo(tipo);

        double saldoFinal = cuenta.getSaldo() * (1 + tasa);
        cuenta.setSaldoFinal(Math.round(saldoFinal * 100.0) / 100.0);
        log.info("Interes aplicado a cuenta {} ({}): {} -> {}", cuenta.getCuentaId(), tipo,
                cuenta.getSaldo(), cuenta.getSaldoFinal());

        return cuenta;
    }
}
