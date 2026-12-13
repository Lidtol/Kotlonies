package com.kotlonies_api.config;

import com.kotlonies_api.controller.ControllerIntegrationTestSupport;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * La documentación OpenAPI es pública y describe la seguridad real de la API:
 * cookie de sesión en todas las operaciones y token CSRF en las que modifican.
 */
class OpenApiIntegrationTest extends ControllerIntegrationTestSupport {

    @Test
    void apiDocsEsPublicaYDescribeLosEsquemasDeSeguridad() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Kotlonies API"))
                .andExpect(jsonPath("$.components.securitySchemes.sesion.in").value("cookie"))
                .andExpect(jsonPath("$.components.securitySchemes.sesion.name").value("JSESSIONID"))
                .andExpect(jsonPath("$.components.securitySchemes.csrf.in").value("header"))
                .andExpect(jsonPath("$.components.securitySchemes.csrf.name").value("X-XSRF-TOKEN"));
    }

    @Test
    void lasLecturasPidenSesionYLasEscriturasSesionYCsrf() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/cats'].get.security[0]").isMap())
                .andExpect(jsonPath("$.paths['/api/cats'].get.security[0].keys()", contains("sesion")))
                .andExpect(jsonPath("$.paths['/api/cats'].post.security[0].keys()",
                        containsInAnyOrder("sesion", "csrf")))
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security[0].keys()", contains("csrf")));
    }

    @Test
    void lasOperacionesEstanDocumentadas() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/cats/{id}'].get.summary").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/cats/{id}'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/colonies'].post.responses['409']").exists());
    }

    @Test
    void losListadosDocumentanSusFiltrosYLaPaginacion() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/cats'].get.parameters[*].name",
                        hasItems("colonyId", "status", "page", "size", "sort")))
                .andExpect(jsonPath("$.paths['/api/usuarios'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/incidencias/{id}'].put.responses['409']").exists());
    }

    @Test
    void swaggerUiEsPublica() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
