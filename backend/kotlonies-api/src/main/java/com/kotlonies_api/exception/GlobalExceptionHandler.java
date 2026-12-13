package com.kotlonies_api.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Todas las respuestas de error de la API tienen el formato de ApiError:
 * { "status", "error", "mensaje", "ruta", "timestamp" } y "campos" en los
 * errores de validación.
 *
 * - RecursoNoEncontradoException (y ColonyNotFoundException) -> 404
 * - IllegalArgumentException (reglas de negocio)              -> 400
 * - MethodArgumentNotValidException (@Valid en los DTO)       -> 400
 * - HttpMessageNotReadableException (JSON mal formado)        -> 400
 * - DataIntegrityViolationException                           -> 400
 * - DuplicateColonyNameException                              -> 409
 * - CredencialesInvalidasException / AuthenticationException  -> 401
 * - AccessDeniedException (@PreAuthorize)                     -> 403
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(RecursoNoEncontradoException.class)
        public ResponseEntity<ApiError> manejarNoEncontrado(
                        RecursoNoEncontradoException exception, HttpServletRequest request) {
                return responder(HttpStatus.NOT_FOUND, "Recurso no encontrado",
                                exception.getMessage(), request);
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiError> manejarValidacion(
                        MethodArgumentNotValidException exception, HttpServletRequest request) {
                Map<String, String> errores = new LinkedHashMap<>();

                exception.getBindingResult()
                                .getFieldErrors()
                                .forEach(error -> errores.putIfAbsent(
                                                error.getField(),
                                                error.getDefaultMessage()));

                ApiError cuerpo = ApiError.conCampos(
                                HttpStatus.BAD_REQUEST.value(),
                                "Datos no válidos",
                                "Revisa los campos marcados",
                                request.getRequestURI(),
                                errores);

                return ResponseEntity.badRequest().body(cuerpo);
        }

        @ExceptionHandler(CredencialesInvalidasException.class)
        public ResponseEntity<ApiError> manejarCredenciales(
                        CredencialesInvalidasException exception, HttpServletRequest request) {
                return responder(HttpStatus.UNAUTHORIZED, "Autenticación fallida",
                                exception.getMessage(), request);
        }

        @ExceptionHandler(AuthenticationException.class)
        public ResponseEntity<ApiError> manejarAutenticacion(
                        AuthenticationException exception, HttpServletRequest request) {
                return responder(HttpStatus.UNAUTHORIZED, "Autenticación fallida",
                                "Correo o contraseña incorrectos", request);
        }

        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<ApiError> manejarAccesoDenegado(
                        AccessDeniedException exception, HttpServletRequest request) {
                return responder(HttpStatus.FORBIDDEN, "Acceso denegado",
                                "No tienes permisos para esta operación", request);
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiError> manejarIlegal(
                        IllegalArgumentException exception, HttpServletRequest request) {
                return responder(HttpStatus.BAD_REQUEST, "Petición no válida",
                                exception.getMessage(), request);
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ApiError> manejarCuerpoIlegible(
                        HttpMessageNotReadableException exception, HttpServletRequest request) {
                return responder(HttpStatus.BAD_REQUEST, "Petición no válida",
                                "El cuerpo de la petición no es un JSON válido o tiene valores incorrectos",
                                request);
        }

        @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
        public ResponseEntity<ApiError> manejarIntegridad(
                        org.springframework.dao.DataIntegrityViolationException exception,
                        HttpServletRequest request) {
                return responder(HttpStatus.BAD_REQUEST, "Petición no válida",
                                "Los datos violan las restricciones de la base de datos", request);
        }

        @ExceptionHandler(DuplicateColonyNameException.class)
        public ResponseEntity<ApiError> manejarColoniaDuplicada(
                        DuplicateColonyNameException exception, HttpServletRequest request) {
                return responder(HttpStatus.CONFLICT, "Conflicto", exception.getMessage(), request);
        }

        private ResponseEntity<ApiError> responder(
                        HttpStatus status, String error, String mensaje, HttpServletRequest request) {
                return ResponseEntity
                                .status(status)
                                .body(ApiError.of(status.value(), error, mensaje, request.getRequestURI()));
        }
}
