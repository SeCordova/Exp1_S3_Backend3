package com.duoc.bank.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.duoc.bank.exception.InvalidDataException;

/**
 * Normaliza las fechas del sistema legacy. Se aceptan los 4 formatos
 * detectados en los CSV (yyyy-MM-dd, yyyy/MM/dd, dd-MM-yyyy, dd/MM/yyyy)
 * y todo lo demas se rechaza con InvalidDataException (omitible via skip).
 */
public final class FechaUtils {

    private static final List<DateTimeFormatter> FORMATOS_LEGACY = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
    );

    private FechaUtils() {
    }

    /** Devuelve la fecha en formato ISO yyyy-MM-dd o lanza InvalidDataException. */
    public static String normalizar(String fechaCruda) {
        if (fechaCruda == null || fechaCruda.isBlank()) {
            throw new InvalidDataException("Fecha vacia o nula");
        }
        String fecha = fechaCruda.trim();
        for (DateTimeFormatter formato : FORMATOS_LEGACY) {
            try {
                return LocalDate.parse(fecha, formato).format(DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (DateTimeParseException ignorado) {
                // se prueba el siguiente formato conocido
            }
        }
        throw new InvalidDataException("Formato de fecha invalido: " + fecha);
    }
}
