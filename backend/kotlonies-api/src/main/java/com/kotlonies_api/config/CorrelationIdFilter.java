package com.kotlonies_api.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Da a cada petición un identificador de correlación (X-Correlation-ID).
 *
 * - Si el cliente lo envía y tiene un formato seguro, se reutiliza; si no,
 *   se genera un UUID nuevo.
 * - Se guarda en el MDC de SLF4J con la clave "correlationId", así que
 *   aparece en todas las líneas de log de esa petición (ver
 *   logging.pattern.correlation en application.properties).
 * - Se devuelve en la cabecera X-Correlation-ID de la respuesta, también en
 *   los 401/403 de Spring Security, porque este filtro va antes que ellos.
 *
 * Con ese identificador, un error que ve el usuario se puede buscar en el log.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String CABECERA = "X-Correlation-ID";
    public static final String CLAVE_MDC = "correlationId";

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);

    // Solo letras, números, guiones, guiones bajos y puntos, hasta 64 caracteres.
    // Así un cliente no puede meter saltos de línea en el log (log injection)
    // ni cabeceras enormes.
    private static final Pattern FORMATO_VALIDO = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String correlationId = obtenerOGenerar(request.getHeader(CABECERA));
        long inicio = System.nanoTime();

        MDC.put(CLAVE_MDC, correlationId);
        // La cabecera se pone antes de seguir: si se esperara al final,
        // la respuesta podría estar ya enviada y no se podría añadir.
        response.setHeader(CABECERA, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            log.info("{} {} -> {} ({} ms)",
                    request.getMethod(),
                    request.getRequestURI(),
                    response.getStatus(),
                    (System.nanoTime() - inicio) / 1_000_000);
            // Los hilos del servidor se reutilizan: si no se borra, la
            // siguiente petición de este hilo heredaría el identificador.
            MDC.remove(CLAVE_MDC);
        }
    }

    static String obtenerOGenerar(String recibido) {
        if (recibido != null && FORMATO_VALIDO.matcher(recibido).matches()) {
            return recibido;
        }
        return UUID.randomUUID().toString();
    }
}
