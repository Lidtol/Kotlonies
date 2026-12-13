package com.kotlonies_api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

/**
 * Describe la API en OpenAPI 3 (JSON en /v3/api-docs, interfaz en /swagger-ui.html).
 *
 * La API no usa tokens: se autentica con la cookie de sesión JSESSIONID que
 * crea POST /api/auth/login, y las peticiones que modifican datos (POST, PUT,
 * PATCH, DELETE) necesitan además el token CSRF. Ese token llega en la cookie
 * XSRF-TOKEN y hay que devolverlo en la cabecera X-XSRF-TOKEN. Las dos cosas se
 * declaran como esquemas de seguridad para que el contrato lo refleje.
 */
@Configuration
public class OpenApiConfig {

    static final String SESION = "sesion";
    static final String CSRF = "csrf";

    private static final Set<PathItem.HttpMethod> METODOS_QUE_MODIFICAN = Set.of(
            PathItem.HttpMethod.POST,
            PathItem.HttpMethod.PUT,
            PathItem.HttpMethod.PATCH,
            PathItem.HttpMethod.DELETE
    );

    private static final Set<String> RUTAS_SIN_SESION = Set.of(
            "/api/auth/login",
            "/api/auth/logout"
    );

    @Bean
    public OpenAPI kotloniesOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Kotlonies API")
                        .version("1.0")
                        .description("""
                                API REST para gestionar colonias felinas: colonias, gatos, \
                                incidencias, tareas y usuarios.

                                **Autenticación:** POST /api/auth/login con email y contraseña. \
                                El servidor devuelve la cookie de sesión JSESSIONID, que el \
                                navegador envía solo en las peticiones siguientes.

                                **CSRF:** las peticiones POST, PUT, PATCH y DELETE deben llevar \
                                la cabecera X-XSRF-TOKEN con el valor de la cookie XSRF-TOKEN. \
                                Swagger UI lo hace automáticamente.

                                **Roles:** ADMIN (todo), CUIDADOR (crear y editar), CONSULTA (solo lectura)."""))
                .components(new Components()
                        .addSecuritySchemes(SESION, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("JSESSIONID")
                                .description("Cookie de sesión que crea POST /api/auth/login"))
                        .addSecuritySchemes(CSRF, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-XSRF-TOKEN")
                                .description("Valor de la cookie XSRF-TOKEN. Obligatorio en POST, PUT, PATCH y DELETE")));
    }

    /**
     * Asigna a cada operación la seguridad que exige SecurityConfig:
     * - GET: sesión.
     * - POST/PUT/PATCH/DELETE: sesión y token CSRF a la vez.
     * - login y logout: solo CSRF (todavía no hay sesión).
     */
    @Bean
    public OpenApiCustomizer seguridadPorOperacion() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((ruta, item) ->
                    item.readOperationsMap().forEach((metodo, operacion) ->
                            operacion.setSecurity(List.of(requisito(ruta, metodo)))));
        };
    }

    private static SecurityRequirement requisito(String ruta, PathItem.HttpMethod metodo) {
        SecurityRequirement requisito = new SecurityRequirement();
        if (!RUTAS_SIN_SESION.contains(ruta)) {
            requisito.addList(SESION);
        }
        if (METODOS_QUE_MODIFICAN.contains(metodo)) {
            requisito.addList(CSRF);
        }
        return requisito;
    }
}
