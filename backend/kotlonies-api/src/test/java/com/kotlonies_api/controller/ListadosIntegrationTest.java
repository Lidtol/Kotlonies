package com.kotlonies_api.controller;

import com.kotlonies_api.model.Colony;
import com.kotlonies_api.model.EstadoIncidencia;
import com.kotlonies_api.model.EstadoTarea;
import com.kotlonies_api.model.Incidencia;
import com.kotlonies_api.model.Tarea;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Filtros con @RequestParam y paginación opcional de los listados.
 * Sin ?page ni ?size la respuesta sigue siendo un array (lo que espera el frontend).
 */
class ListadosIntegrationTest extends ControllerIntegrationTestSupport {

    private Colony norte;
    private Colony sur;

    @BeforeEach
    void crearDatos() {
        crearUsuario("consulta-listados@kotlonies.test", "CONSULTA", true);
        norte = crearColonia("Norte");
        sur = crearColonia("Sur");
        crearGato(norte, "Nala", "EN_COLONIA");
        crearGato(norte, "Bimba", "EN_COLONIA");
        crearGato(sur, "Coco", "EN_COLONIA");
    }

    private MockHttpServletRequestBuilder consultar(String url) {
        return get(url).with(user("consulta-listados@kotlonies.test").roles("CONSULTA"));
    }

    @Test
    void sinParametrosDePaginacion_devuelveUnArray() throws Exception {
        mockMvc.perform(consultar("/api/cats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void gatosFiltradosPorColonia() throws Exception {
        mockMvc.perform(consultar("/api/cats?colonyId=" + norte.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Nala", "Bimba")));
    }

    @Test
    void tareasFiltradasPorCompletada() throws Exception {
        crearTarea(norte, null, "Pendiente");
        Tarea hecha = crearTarea(norte, null, "Hecha");
        hecha.setEstado(EstadoTarea.COMPLETADA);
        tareaRepository.save(hecha);

        mockMvc.perform(consultar("/api/tareas?completada=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titulo").value("Hecha"));

        mockMvc.perform(consultar("/api/tareas?completada=false"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titulo").value("Pendiente"));
    }

    @Test
    void incidenciasFiltradasPorEstadoYColonia() throws Exception {
        crearIncidencia(norte, null, "Abierta en Norte");
        crearIncidencia(sur, null, "Abierta en Sur");
        Incidencia enProceso = crearIncidencia(norte, null, "En proceso en Norte");
        enProceso.setEstado(EstadoIncidencia.EN_PROCESO);
        incidenciaRepository.save(enProceso);

        mockMvc.perform(consultar("/api/incidencias?estado=ABIERTA&colonyId=" + norte.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titulo").value("Abierta en Norte"));
    }

    @Test
    void coloniasFiltradasPorActiva() throws Exception {
        sur.setActive(false);
        colonyRepository.save(sur);

        mockMvc.perform(consultar("/api/colonies?active=false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Sur"));
    }

    @Test
    void conPageYSize_devuelveUnaPaginaDeDto() throws Exception {
        mockMvc.perform(consultar("/api/cats?page=0&size=2&sort=name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(2)))
                .andExpect(jsonPath("$.contenido[0].name").value("Bimba"))
                .andExpect(jsonPath("$.contenido[1].name").value("Coco"))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamanio").value(2))
                .andExpect(jsonPath("$.totalElementos").value(3))
                .andExpect(jsonPath("$.totalPaginas").value(2))
                .andExpect(jsonPath("$.primera").value(true))
                .andExpect(jsonPath("$.ultima").value(false));

        mockMvc.perform(consultar("/api/cats?page=1&size=2&sort=name"))
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.contenido[0].name").value("Nala"))
                .andExpect(jsonPath("$.ultima").value(true));
    }

    @Test
    void filtroYPaginacionJuntos() throws Exception {
        mockMvc.perform(consultar("/api/cats?colonyId=" + norte.getId() + "&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(2))
                .andExpect(jsonPath("$.contenido", hasSize(2)));
    }

    @Test
    void tamanioDePaginaLimitadoA100() throws Exception {
        mockMvc.perform(consultar("/api/cats?size=5000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tamanio").value(100));
    }

    @Test
    void ordenDescendenteSinPaginar() throws Exception {
        mockMvc.perform(consultar("/api/cats?sort=name,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Nala"))
                .andExpect(jsonPath("$[2].name").value("Bimba"));
    }

    @Test
    void ordenarPorUnAtributoNoPermitido_retorna400() throws Exception {
        mockMvc.perform(consultar("/api/cats?sort=colony.name"))
                .andExpect(status().isBadRequest());
    }
}
