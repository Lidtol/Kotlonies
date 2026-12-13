package com.kotlonies_api.controller;

import com.kotlonies_api.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Comprueba que todos los errores de la API salen con el mismo formato JSON
 * (ApiError): status, error, mensaje, ruta y timestamp.
 */
class ErroresApiIntegrationTest extends ControllerIntegrationTestSupport {

    @Test
    void recursoNoEncontrado_usaElFormatoComun() throws Exception {
        Usuario admin = crearUsuario("admin-errores-404@kotlonies.test", "ADMIN", true);

        mockMvc.perform(get("/api/cats/{id}", 999999)
                        .with(user(admin.getEmail()).roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Recurso no encontrado"))
                .andExpect(jsonPath("$.mensaje").isNotEmpty())
                .andExpect(jsonPath("$.ruta").value("/api/cats/999999"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.campos").doesNotExist());
    }

    @Test
    void errorDeValidacion_incluyeLosCampos() throws Exception {
        Usuario admin = crearUsuario("admin-errores-400@kotlonies.test", "ADMIN", true);

        mockMvc.perform(post("/api/colonies")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"location\":\"Sevilla\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Datos no válidos"))
                .andExpect(jsonPath("$.campos.name").isNotEmpty())
                .andExpect(jsonPath("$.ruta").value("/api/colonies"));
    }

    @Test
    void coloniaConNombreRepetido_retorna409() throws Exception {
        Usuario admin = crearUsuario("admin-errores-colonia@kotlonies.test", "ADMIN", true);
        crearColonia("Colonia Repetida");

        mockMvc.perform(post("/api/colonies")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"colonia repetida\",\"location\":\"Sevilla\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflicto"));
    }

    @Test
    void usuarioConEmailRepetido_retorna409() throws Exception {
        Usuario admin = crearUsuario("admin-errores-email@kotlonies.test", "ADMIN", true);
        crearUsuario("repetido@kotlonies.test", "CUIDADOR", true);

        mockMvc.perform(post("/api/usuarios")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Otro\",\"email\":\"REPETIDO@kotlonies.test\","
                                + "\"password\":\"Password123!\",\"rol\":\"CUIDADOR\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un usuario con el correo REPETIDO@kotlonies.test"));
    }

    @Test
    void idMalFormado_retorna400Limpio() throws Exception {
        Usuario admin = crearUsuario("admin-errores-id@kotlonies.test", "ADMIN", true);

        mockMvc.perform(get("/api/cats/abc")
                        .with(user(admin.getEmail()).roles("ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensaje").value("El parámetro \"id\" debe ser de tipo Long"))
                .andExpect(jsonPath("$.mensaje").value(not(containsString("NumberFormatException"))));
    }

    @Test
    void rutaInexistente_retorna404ConElFormatoComun() throws Exception {
        Usuario admin = crearUsuario("admin-errores-ruta@kotlonies.test", "ADMIN", true);

        mockMvc.perform(get("/api/no-existe")
                        .with(user(admin.getEmail()).roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.ruta").value("/api/no-existe"));
    }

    @Test
    void metodoNoPermitido_retorna405ConCabeceraAllow() throws Exception {
        Usuario admin = crearUsuario("admin-errores-405@kotlonies.test", "ADMIN", true);

        mockMvc.perform(delete("/api/colonies")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Método no permitido"));
    }

    @Test
    void cuerpoQueNoEsJson_retorna415() throws Exception {
        Usuario admin = crearUsuario("admin-errores-415@kotlonies.test", "ADMIN", true);

        mockMvc.perform(post("/api/colonies")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("name=Norte"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void sinSesion_retorna401ConElFormatoComun() throws Exception {
        mockMvc.perform(get("/api/cats"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("No autenticado"))
                .andExpect(jsonPath("$.ruta").value("/api/cats"));
    }

    @Test
    void sinTokenCsrf_retorna403ConElFormatoComun() throws Exception {
        Usuario admin = crearUsuario("admin-errores-csrf@kotlonies.test", "ADMIN", true);

        mockMvc.perform(post("/api/colonies")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sin CSRF\",\"location\":\"Sevilla\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.mensaje").value("Falta el token CSRF o no es válido"));
    }

    @Test
    void rolSinPermiso_retorna403ConElFormatoComun() throws Exception {
        Usuario consulta = crearUsuario("consulta-errores-403@kotlonies.test", "CONSULTA", true);

        mockMvc.perform(get("/api/usuarios")
                        .with(user(consulta.getEmail()).roles("CONSULTA")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acceso denegado"));
    }

    @Test
    void usuarioDesactivadoConSesionAbierta_retorna401ConElFormatoComun() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-errores-inactivo@kotlonies.test", "CUIDADOR", true);
        MockHttpSession sesion = login(cuidador.getEmail(), "Password123!");
        cuidador.setActivo(false);
        usuarioRepository.save(cuidador);

        mockMvc.perform(get("/api/cats").session(sesion))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").value("La sesión ya no es válida. Inicia sesión nuevamente."));
    }
}
