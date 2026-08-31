package com.duoc.bank.exception;

/**
 * Excepcion de negocio lanzada cuando un registro del legacy no cumple
 * las reglas de consistencia. Es manejada por la CustomSkipPolicy.
 */
public class InvalidDataException extends RuntimeException {

    public InvalidDataException(String message) {
        super(message);
    }
}
