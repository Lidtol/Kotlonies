package com.kotlonies_api.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Tabla completa de transiciones de EstadoIncidencia. */
class EstadoIncidenciaTest {

    @ParameterizedTest(name = "{0} -> {1} permitido")
    @CsvSource({
            "ABIERTA, EN_PROCESO",
            "ABIERTA, RESUELTA",
            "EN_PROCESO, RESUELTA",
            "RESUELTA, CERRADA",
            "RESUELTA, EN_PROCESO"
    })
    void transicionesPermitidas(EstadoIncidencia origen, EstadoIncidencia destino) {
        assertThat(origen.puedePasarA(destino)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} prohibido")
    @CsvSource({
            "ABIERTA, CERRADA",
            "EN_PROCESO, ABIERTA",
            "EN_PROCESO, CERRADA",
            "RESUELTA, ABIERTA",
            "CERRADA, ABIERTA",
            "CERRADA, EN_PROCESO",
            "CERRADA, RESUELTA"
    })
    void transicionesProhibidas(EstadoIncidencia origen, EstadoIncidencia destino) {
        assertThat(origen.puedePasarA(destino)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(EstadoIncidencia.class)
    void quedarseEnElMismoEstadoSiempreEstaPermitido(EstadoIncidencia estado) {
        assertThat(estado.puedePasarA(estado)).isTrue();
    }
}
