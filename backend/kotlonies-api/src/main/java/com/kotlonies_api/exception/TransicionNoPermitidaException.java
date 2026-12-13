package com.kotlonies_api.exception;

/**
 * Se intenta llevar una incidencia o una tarea a un estado al que no puede
 * pasar desde el actual (p. ej. reabrir una incidencia CERRADA). La petición
 * está bien formada, pero choca con el estado actual del recurso: por eso el
 * GlobalExceptionHandler la convierte en 409 Conflict y no en 400.
 */
public class TransicionNoPermitidaException extends RuntimeException {

    public TransicionNoPermitidaException(String mensaje) {
        super(mensaje);
    }
}
