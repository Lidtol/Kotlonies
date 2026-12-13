package com.kotlonies_api.validation;

import com.kotlonies_api.dto.CatRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba @FechaPasada sobre el DTO real (CatRequest.birthDate) con el reloj
 * fijado en el 13/12/2026, para que el resultado no dependa del día en que se
 * ejecuten los tests.
 */
class FechaPasadaValidatorTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void crearValidador() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneId.of("Europe/Madrid"));
        factory = Validation.byDefaultProvider()
                .configure()
                .clockProvider(() -> reloj)
                .buildValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cerrar() {
        factory.close();
    }

    private Set<ConstraintViolation<CatRequest>> validar(String birthDate) {
        return validator.validateValue(CatRequest.class, "birthDate", birthDate);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2020-05-10", "2024-02-29", "2026-12-13"})
    void aceptaFechasRealesPasadasOHoy(String fecha) {
        assertThat(validar(fecha)).isEmpty();
    }

    @Test
    void aceptaNullPorqueLaFechaEsOpcional() {
        assertThat(validar(null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "2026-12-14",   // mañana
            "2030-01-01",   // futura
            "2024-02-30",   // no existe
            "2023-02-29",   // 2023 no es bisiesto
            "2021-13-01",   // mes 13
            "10/05/2020",   // otro formato
            "2021-5-1",     // sin ceros a la izquierda
            "",
            "ayer"
    })
    void rechazaFechasFuturasInexistentesOMalFormadas(String fecha) {
        Set<ConstraintViolation<CatRequest>> errores = validar(fecha);

        assertThat(errores).hasSize(1);
        assertThat(errores.iterator().next().getMessage())
                .isEqualTo("La fecha de nacimiento debe tener formato AAAA-MM-DD, existir y no ser futura");
    }
}
