package com.kotlonies_api.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Comprueba la configuración real (src/main/resources), no la de los tests,
 * para que nadie vuelva a dejar una contraseña por defecto en el repositorio.
 */
class ApplicationPropertiesTest {

    @Test
    void laContrasenaDeLaBaseDeDatosNoTieneValorPorDefecto() throws IOException {
        Properties properties = new Properties();
        Path fichero = Path.of("src/main/resources/application.properties");

        try (Reader reader = Files.newBufferedReader(fichero, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }

        assertEquals("${DB_PASSWORD}", properties.getProperty("spring.datasource.password"));
    }
}
