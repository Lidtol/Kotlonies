package com.kotlonies_api.config;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filtro = new CorrelationIdFilter();

    @Test
    void reutilizaElIdQueEnviaElCliente() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/colonies");
        request.addHeader(CorrelationIdFilter.CABECERA, "demo-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> enElMdc = new AtomicReference<>();

        filtro.doFilter(request, response,
                (req, res) -> enElMdc.set(MDC.get(CorrelationIdFilter.CLAVE_MDC)));

        assertEquals("demo-123", enElMdc.get());
        assertEquals("demo-123", response.getHeader(CorrelationIdFilter.CABECERA));
    }

    @Test
    void generaUnUuidSiNoLlegaCabecera() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/colonies");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> enElMdc = new AtomicReference<>();

        filtro.doFilter(request, response,
                (req, res) -> enElMdc.set(MDC.get(CorrelationIdFilter.CLAVE_MDC)));

        String devuelto = response.getHeader(CorrelationIdFilter.CABECERA);
        assertNotNull(devuelto);
        assertDoesNotThrow(() -> UUID.fromString(devuelto));
        assertEquals(devuelto, enElMdc.get());
    }

    @Test
    void sustituyeUnIdConCaracteresPeligrosos() {
        // Un salto de línea permitiría escribir líneas falsas en el log.
        String malicioso = "abc\nINFO Login correcto de admin";

        String resultado = CorrelationIdFilter.obtenerOGenerar(malicioso);

        assertNotEquals(malicioso, resultado);
        assertDoesNotThrow(() -> UUID.fromString(resultado));
    }

    @Test
    void sustituyeUnIdDemasiadoLargo() {
        String largo = "a".repeat(65);

        assertNotEquals(largo, CorrelationIdFilter.obtenerOGenerar(largo));
        assertEquals("a".repeat(64), CorrelationIdFilter.obtenerOGenerar("a".repeat(64)));
    }

    @Test
    void limpiaElMdcAlTerminarAunqueHayaExcepcion() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/colonies");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(ServletException.class, () -> filtro.doFilter(request, response,
                (req, res) -> {
                    throw new ServletException("fallo en un controlador");
                }));

        assertNull(MDC.get(CorrelationIdFilter.CLAVE_MDC));
        assertNotNull(response.getHeader(CorrelationIdFilter.CABECERA));
    }
}
