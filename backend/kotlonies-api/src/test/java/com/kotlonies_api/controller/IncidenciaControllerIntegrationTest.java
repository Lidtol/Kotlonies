package com.kotlonies_api.controller;

import com.kotlonies_api.model.Colony;
import com.kotlonies_api.model.EstadoIncidencia;
import com.kotlonies_api.model.Incidencia;
import com.kotlonies_api.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class IncidenciaControllerIntegrationTest extends ControllerIntegrationTestSupport {

    private String cuerpo(String titulo, EstadoIncidencia estado) {
        return "{\"titulo\":\"" + titulo + "\",\"descripcion\":\"Pata trasera\",\"tipo\":\"SALUD\","
                + "\"prioridad\":\"MEDIA\",\"estado\":\"" + estado + "\"}";
    }

    @Test
    void avanzarDeAbiertaAEnProceso_retorna200() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-inc-avanza@kotlonies.test", "CUIDADOR", true);
        Incidencia incidencia = crearIncidencia(crearColonia("Colonia Inc 1"), null, "Cojea");

        mockMvc.perform(put("/api/incidencias/{id}", incidencia.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Cojea", EstadoIncidencia.EN_PROCESO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"));
    }

    @Test
    void reabrirUnaIncidenciaCerrada_retorna409YNoLaModifica() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-inc-cerrada@kotlonies.test", "CUIDADOR", true);
        Colony colonia = crearColonia("Colonia Inc 2");
        Incidencia incidencia = crearIncidencia(colonia, null, "Cojea");
        incidencia.setEstado(EstadoIncidencia.CERRADA);
        incidenciaRepository.save(incidencia);

        mockMvc.perform(put("/api/incidencias/{id}", incidencia.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Otro título", EstadoIncidencia.ABIERTA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflicto"))
                .andExpect(jsonPath("$.mensaje").value(
                        "Una incidencia no puede pasar de CERRADA a ABIERTA. "
                                + "Estados posibles desde CERRADA: ninguno, es un estado final"));

        Incidencia guardada = incidenciaRepository.findById(incidencia.getId()).orElseThrow();
        assertEquals(EstadoIncidencia.CERRADA, guardada.getEstado());
        assertEquals("Cojea", guardada.getTitulo());
    }

    @Test
    void editarSinCambiarDeEstado_estaPermitidoAunqueEsteCerrada() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-inc-mismo@kotlonies.test", "CUIDADOR", true);
        Incidencia incidencia = crearIncidencia(crearColonia("Colonia Inc 3"), null, "Cojea");
        incidencia.setEstado(EstadoIncidencia.CERRADA);
        incidenciaRepository.save(incidencia);

        mockMvc.perform(put("/api/incidencias/{id}", incidencia.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("Cojeaba de la pata trasera", EstadoIncidencia.CERRADA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Cojeaba de la pata trasera"));
    }
}
