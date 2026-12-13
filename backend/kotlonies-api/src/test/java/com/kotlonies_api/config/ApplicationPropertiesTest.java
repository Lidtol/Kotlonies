package com.kotlonies_api.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Comprueba la configuración real (src/main/resources), no la de los tests,
 * para que nadie vuelva a dejar una contraseña por defecto en el repositorio
 * ni vuelva a dejar que Hibernate cambie las tablas (ddl-auto=update).
 */
class ApplicationPropertiesTest {

    @Test
    void laContrasenaDeLaBaseDeDatosNoTieneValorPorDefecto() throws IOException {
        assertEquals("${DB_PASSWORD}", cargar().getProperty("spring.datasource.password"));
    }

    @Test
    void elEsquemaLoCreaSchemaSqlYHibernateSoloLoValida() throws IOException {
        Properties properties = cargar();

        assertEquals("validate", properties.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertEquals("always", properties.getProperty("spring.sql.init.mode"));
        assertTrue(Files.exists(Path.of("src/main/resources/schema.sql")));
    }

    private Properties cargar() throws IOException {
        Properties properties = new Properties();
        Path fichero = Path.of("src/main/resources/application.properties");

        try (Reader reader = Files.newBufferedReader(fichero, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }
}
