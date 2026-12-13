package com.kotlonies_api.config;

import com.kotlonies_api.exception.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Escribe los 401 y 403 que se producen en los filtros de Spring Security.
 *
 * Esos errores ocurren antes de llegar al controlador, así que el
 * GlobalExceptionHandler (@RestControllerAdvice) no los ve. Antes se usaba
 * response.sendError(), que devolvía el JSON por defecto de Spring Boot con
 * otro formato. Aquí se escribe directamente un ApiError, igual que en el resto.
 */
@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    public SecurityErrorHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /** Petición sin sesión a una ruta protegida. */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        escribir(request, response, HttpStatus.UNAUTHORIZED, "No autenticado",
                "Debes iniciar sesión para acceder a este recurso");
    }

    /** Usuario autenticado sin permiso, o petición sin token CSRF válido. */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException {
        String mensaje = exception instanceof CsrfException
                ? "Falta el token CSRF o no es válido"
                : "No tienes permisos para esta operación";
        escribir(request, response, HttpStatus.FORBIDDEN, "Acceso denegado", mensaje);
    }

    public void escribir(HttpServletRequest request, HttpServletResponse response,
                         HttpStatus status, String error, String mensaje) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        jsonMapper.writeValue(response.getOutputStream(),
                ApiError.of(status.value(), error, mensaje, request.getRequestURI()));
    }
}
