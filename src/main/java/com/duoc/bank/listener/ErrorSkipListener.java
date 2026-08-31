package com.duoc.bank.listener;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.SkipListener;

/**
 * SkipListener generico: cada registro omitido en lectura, proceso o
 * escritura se registra en un archivo errores-<job>.csv dentro de la
 * carpeta de salida, ademas de quedar en el log de consola.
 */
public class ErrorSkipListener<T, S> implements SkipListener<T, S> {

    private static final Logger log = LoggerFactory.getLogger(ErrorSkipListener.class);

    private final Path archivoErrores;

    public ErrorSkipListener(String outputDir, String nombreJob) {
        this.archivoErrores = Path.of(outputDir, "errores-" + nombreJob + ".csv");
        try {
            Files.createDirectories(archivoErrores.getParent());
        } catch (IOException e) {
            log.error("No se pudo crear la carpeta de salida {}: {}", outputDir, e.getMessage());
        }
    }

    @Override
    public void onSkipInRead(Throwable throwable) {
        log.warn("Linea omitida debido a un error en la lectura: {}", throwable.getMessage());
        escribir("READ;" + limpiar(throwable.getMessage()));
    }

    @Override
    public void onSkipInProcess(T item, Throwable throwable) {
        log.warn("SkipListener activado - Error al procesar registro: {}", item);
        escribir("PROCESS;" + limpiar(String.valueOf(item)) + ";" + limpiar(throwable.getMessage()));
    }

    @Override
    public void onSkipInWrite(S item, Throwable throwable) {
        log.warn("SkipListener activado - Error al escribir registro: {}", item);
        escribir("WRITE;" + limpiar(String.valueOf(item)) + ";" + limpiar(throwable.getMessage()));
    }

    private synchronized void escribir(String linea) {
        try (BufferedWriter writer = Files.newBufferedWriter(archivoErrores,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(linea);
            writer.newLine();
        } catch (IOException e) {
            log.error("No se pudo escribir en {}: {}", archivoErrores, e.getMessage());
        }
    }

    private String limpiar(String texto) {
        return texto == null ? "" : texto.replace('\n', ' ').replace('\r', ' ');
    }
}
