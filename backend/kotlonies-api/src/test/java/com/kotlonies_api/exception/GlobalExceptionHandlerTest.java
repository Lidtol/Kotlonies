package com.kotlonies_api.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void violacionDeIntegridad_devuelve409SinElMensajeDeLaBaseDeDatos() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/usuarios");
        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "Duplicate entry 'ana@kotlonies.test' for key 'usuarios.UK_email'");

        ResponseEntity<ApiError> respuesta = handler.manejarIntegridad(exception, request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody().status()).isEqualTo(409);
        assertThat(respuesta.getBody().ruta()).isEqualTo("/api/usuarios");
        assertThat(respuesta.getBody().mensaje())
                .doesNotContain("UK_email")
                .doesNotContain("Duplicate entry");
    }
}
