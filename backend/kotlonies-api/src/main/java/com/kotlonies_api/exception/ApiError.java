package com.kotlonies_api.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Cuerpo único de todas las respuestas de error de la API.
 *
 * {
 *   "status": 409,
 *   "error": "Conflicto",
 *   "mensaje": "Ya existe una colonia con el nombre \"Norte\"",
 *   "ruta": "/api/colonies",
 *   "timestamp": "2026-12-13T16:10:33.269+01:00",
 *   "campos": { "name": "El nombre es obligatorio" }   <- solo en errores de validación
 * }
 *
 * "error" y "mensaje" se mantienen con el mismo nombre que antes porque el
 * frontend los lee (error.mensaje y error.campos).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        int status,
        String error,
        String mensaje,
        String ruta,
        OffsetDateTime timestamp,
        Map<String, String> campos
) {

    public static ApiError of(int status, String error, String mensaje, String ruta) {
        return new ApiError(status, error, mensaje, ruta, OffsetDateTime.now(), null);
    }

    public static ApiError conCampos(int status, String error, String mensaje,
                                     String ruta, Map<String, String> campos) {
        return new ApiError(status, error, mensaje, ruta, OffsetDateTime.now(), campos);
    }
}
