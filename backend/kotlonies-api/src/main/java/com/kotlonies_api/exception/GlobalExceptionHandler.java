package com.kotlonies_api.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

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
 * - RecursoDuplicadoException (colonia o correo repetidos)    -> 409
 * - DataIntegrityViolationException (restricción de la BD)    -> 409
 * - TransicionNoPermitidaException (cambio de estado inválido) -> 409
 * - CredencialesInvalidasException / AuthenticationException  -> 401
 * - AccessDeniedException (@PreAuthorize)                     -> 403
 * - MethodArgumentTypeMismatchException (/api/cats/abc)       -> 400
 * - MissingServletRequestParameterException                   -> 400
 * - NoResourceFoundException (ruta que no existe)             -> 404
 * - HttpRequestMethodNotSupportedException                    -> 405
 * - HttpMediaTypeNotSupportedException                        -> 415
 * - Cualquier otra excepción                                  -> 500 sin detalles
 *
 * Los 401 y 403 que se producen en los filtros de Spring Security (sin sesión,
 * sin token CSRF) no pasan por aquí: los escribe SecurityErrorHandler con el
 * mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

        private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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

        /**
         * Nombre de colonia o correo repetidos: la petición es correcta pero
         * choca con datos que ya existen, por eso es 409 y no 400.
         */
        @ExceptionHandler(RecursoDuplicadoException.class)
        public ResponseEntity<ApiError> manejarDuplicado(
                        RecursoDuplicadoException exception, HttpServletRequest request) {
                return responder(HttpStatus.CONFLICT, "Conflicto", exception.getMessage(), request);
        }

        /**
         * Cambio de estado no permitido (p. ej. reabrir una incidencia CERRADA):
         * la petición es correcta pero choca con el estado actual del recurso.
         */
        @ExceptionHandler(TransicionNoPermitidaException.class)
        public ResponseEntity<ApiError> manejarTransicionNoPermitida(
                        TransicionNoPermitidaException exception, HttpServletRequest request) {
                return responder(HttpStatus.CONFLICT, "Conflicto", exception.getMessage(), request);
        }

        /**
         * Última red de seguridad: si dos peticiones a la vez pasan la comprobación
         * de duplicados del service, la restricción UNIQUE de la base de datos
         * rechaza la segunda. No se devuelve el mensaje de la BD porque revela
         * nombres de tablas, columnas e índices; solo se escribe en el log.
         */
        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<ApiError> manejarIntegridad(
                        DataIntegrityViolationException exception, HttpServletRequest request) {
                log.warn("Violación de integridad en {}: {}", request.getRequestURI(),
                                exception.getMostSpecificCause().getMessage());
                return responder(HttpStatus.CONFLICT, "Conflicto",
                                "La operación choca con datos existentes (registro duplicado o en uso)",
                                request);
        }

        /** Un parámetro de la ruta o de la query no se puede convertir, p. ej. GET /api/cats/abc. */
        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ResponseEntity<ApiError> manejarTipoIncorrecto(
                        MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
                String tipo = exception.getRequiredType() == null
                                ? "el tipo esperado"
                                : exception.getRequiredType().getSimpleName();
                return responder(HttpStatus.BAD_REQUEST, "Petición no válida",
                                "El parámetro \"" + exception.getName() + "\" debe ser de tipo " + tipo,
                                request);
        }

        @ExceptionHandler(MissingServletRequestParameterException.class)
        public ResponseEntity<ApiError> manejarParametroObligatorio(
                        MissingServletRequestParameterException exception, HttpServletRequest request) {
                return responder(HttpStatus.BAD_REQUEST, "Petición no válida",
                                "Falta el parámetro obligatorio \"" + exception.getParameterName() + "\"",
                                request);
        }

        /** La URL no corresponde a ningún endpoint de la API. */
        @ExceptionHandler(NoResourceFoundException.class)
        public ResponseEntity<ApiError> manejarRutaInexistente(
                        NoResourceFoundException exception, HttpServletRequest request) {
                return responder(HttpStatus.NOT_FOUND, "Recurso no encontrado",
                                "No existe la ruta " + request.getRequestURI(), request);
        }

        /** La ruta existe pero no admite ese método (p. ej. DELETE /api/colonies). */
        @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
        public ResponseEntity<ApiError> manejarMetodoNoPermitido(
                        HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
                HttpStatus status = HttpStatus.METHOD_NOT_ALLOWED;
                ResponseEntity.BodyBuilder builder = ResponseEntity.status(status);
                // La cabecera Allow indica qué métodos sí admite la ruta (lo exige HTTP).
                if (exception.getSupportedHttpMethods() != null) {
                        builder.allow(exception.getSupportedHttpMethods().toArray(new HttpMethod[0]));
                }
                return builder.body(ApiError.of(status.value(), "Método no permitido",
                                "La ruta no admite el método " + exception.getMethod(),
                                request.getRequestURI()));
        }

        /** El cuerpo no viene como application/json. */
        @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
        public ResponseEntity<ApiError> manejarTipoDeContenido(
                        HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
                return responder(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado",
                                "El cuerpo debe enviarse como application/json", request);
        }

        /**
         * Cualquier error no previsto. Al cliente solo le llega un mensaje genérico:
         * la traza, el nombre de la clase o el SQL quedan en el log del servidor,
         * porque darían pistas a un atacante.
         *
         * Spring lanza sus propias excepciones (406, 400 de cabeceras, etc.) con el
         * estado ya decidido (interfaz ErrorResponse): se respeta ese estado en
         * lugar de convertirlas en 500.
         */
        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiError> manejarErrorInesperado(
                        Exception exception, HttpServletRequest request) {
                if (exception instanceof ErrorResponse errorDeSpring) {
                        HttpStatus status = HttpStatus.resolve(errorDeSpring.getStatusCode().value());
                        if (status != null && status.is4xxClientError()) {
                                return responder(status, status.getReasonPhrase(),
                                                "La petición no se puede procesar", request);
                        }
                }
                log.error("Error no controlado en {} {}", request.getMethod(), request.getRequestURI(), exception);
                return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                                "Se ha producido un error inesperado. Inténtalo de nuevo más tarde.",
                                request);
        }

        private ResponseEntity<ApiError> responder(
                        HttpStatus status, String error, String mensaje, HttpServletRequest request) {
                return ResponseEntity
                                .status(status)
                                .body(ApiError.of(status.value(), error, mensaje, request.getRequestURI()));
        }
}
