package com.kotlonies_api.exception;

/**
 * Se intenta crear o renombrar algo con un valor que ya usa otro registro
 * (nombre de colonia, correo de usuario...). El GlobalExceptionHandler la
 * convierte en un 409 Conflict: la petición es correcta, pero choca con el
 * estado actual de los datos.
 */
public class RecursoDuplicadoException extends RuntimeException {

    public RecursoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
