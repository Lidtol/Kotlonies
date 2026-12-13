package com.kotlonies_api.controller;

import com.kotlonies_api.model.Colony;
import com.kotlonies_api.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cada POST que crea un recurso responde 201 con la cabecera Location
 * apuntando al recurso nuevo, y esa URL se puede consultar con GET.
 */
class LocationIntegrationTest extends ControllerIntegrationTestSupport {

    @Test
    void crearColonia_devuelveLocationConsultable() throws Exception {
        Usuario admin = crearUsuario("admin-location-colonia@kotlonies.test", "ADMIN", true);

        comprobarLocation(admin, "/api/colonies",
                "{\"name\":\"Colonia Location\",\"location\":\"Sevilla\"}");
    }

    @Test
    void crearGato_devuelveLocationConsultable() throws Exception {
        Usuario admin = crearUsuario("admin-location-gato@kotlonies.test", "ADMIN", true);
        Colony colonia = crearColonia("Colonia Location Gato");

        comprobarLocation(admin, "/api/cats",
                "{\"name\":\"Luna\",\"status\":\"EN_COLONIA\",\"colonyId\":" + colonia.getId() + "}");
    }

    @Test
    void crearIncidencia_devuelveLocationConsultable() throws Exception {
        Usuario admin = crearUsuario("admin-location-incidencia@kotlonies.test", "ADMIN", true);

        comprobarLocation(admin, "/api/incidencias",
                "{\"titulo\":\"Cojea\",\"descripcion\":\"Pata trasera\",\"tipo\":\"SALUD\","
                        + "\"prioridad\":\"MEDIA\",\"estado\":\"ABIERTA\"}");
    }

    @Test
    void crearTarea_devuelveLocationConsultable() throws Exception {
        Usuario admin = crearUsuario("admin-location-tarea@kotlonies.test", "ADMIN", true);

        comprobarLocation(admin, "/api/tareas",
                "{\"titulo\":\"Revisar comedero\",\"tipo\":\"REVISION\","
                        + "\"fechaHora\":\"2030-01-01T10:00:00\"}");
    }

    @Test
    void crearUsuario_devuelveLocationConsultable() throws Exception {
        Usuario admin = crearUsuario("admin-location-usuario@kotlonies.test", "ADMIN", true);

        comprobarLocation(admin, "/api/usuarios",
                "{\"nombre\":\"Nuevo\",\"email\":\"nuevo-location@kotlonies.test\","
                        + "\"password\":\"Password123!\",\"rol\":\"CUIDADOR\"}");
    }

    @Test
    void elFrontendPuedeLeerLaCabeceraLocationPorCors() throws Exception {
        Usuario admin = crearUsuario("admin-location-cors@kotlonies.test", "ADMIN", true);

        mockMvc.perform(post("/api/colonies")
                        .header("Origin", "http://localhost:4200")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Colonia CORS\",\"location\":\"Sevilla\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("Location")));
    }

    private void comprobarLocation(Usuario admin, String ruta, String json) throws Exception {
        MvcResult resultado = mockMvc.perform(post(ruta)
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern("http://localhost" + ruta + "/\\d+")))
                .andReturn();

        String location = resultado.getResponse().getHeader("Location");

        mockMvc.perform(get(location).with(user(admin.getEmail()).roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
