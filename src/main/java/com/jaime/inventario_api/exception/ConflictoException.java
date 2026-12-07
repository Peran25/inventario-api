package com.jaime.inventario_api.exception;

/** Operación incompatible con el estado actual de los datos (duplicados, referencias, stock insuficiente...). */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
