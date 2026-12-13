package com.kotlonies_api.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El filtro va delante de Spring Security, como en el servidor real: así
 * también los 401/403 llevan la cabecera y su línea de log con el id.
 */
@SpringBootTest
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class CorrelationIdIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CorrelationIdFilter correlationIdFilter;

    private MockMvc mockMvc;

    @BeforeEach
    void configurarMockMvc() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .addFilters(correlationIdFilter)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void unaRespuesta401DeSeguridadDevuelveElIdRecibido() throws Exception {
        mockMvc.perform(get("/api/colonies")
                        .header(CorrelationIdFilter.CABECERA, "demo-401"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(CorrelationIdFilter.CABECERA, "demo-401"));
    }

    @Test
    void sinCabeceraLaRespuestaLlevaUnIdGenerado() throws Exception {
        mockMvc.perform(get("/api/colonies"))
                .andExpect(header().string(CorrelationIdFilter.CABECERA,
                        matchesPattern("[0-9a-f-]{36}")));
    }

    @Test
    void elIdApareceEnLaLineaDeLogDeLaPeticion(CapturedOutput salida) throws Exception {
        mockMvc.perform(get("/api/colonies")
                .header(CorrelationIdFilter.CABECERA, "busca-esto-en-el-log"));

        // logging.pattern.correlation=[%X{correlationId:-}] lo añade a cada línea.
        assertThat(salida.getOut())
                .contains("[busca-esto-en-el-log]")
                .containsPattern("\\[busca-esto-en-el-log\\].*GET /api/colonies -> 401");
    }
}
