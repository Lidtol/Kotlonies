package com.kotlonies_api.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void losLogsLlevanElCorrelationIdYLasConsultasSqlNoVanPorSystemOut() throws IOException {
        Properties properties = new Properties();
        Path fichero = Path.of("src/main/resources/application.properties");

        try (Reader reader = Files.newBufferedReader(fichero, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }

        assertTrue(properties.getProperty("logging.pattern.correlation", "")
                .contains("%X{correlationId"));
        // show-sql=true imprime con System.out, sin pasar por SLF4J.
        assertNotEquals("true", properties.getProperty("spring.jpa.show-sql"));
    }

    @Test
    void elCodigoNoEscribeConSystemOutNiSystemErr() throws IOException {
        List<String> infractores;
        try (Stream<Path> ficheros = Files.walk(Path.of("src/main/java"))) {
            infractores = ficheros
                    .filter(f -> f.toString().endsWith(".java"))
                    .filter(f -> {
                        try {
                            String codigo = Files.readString(f, StandardCharsets.UTF_8);
                            return codigo.contains("System.out")
                                    || codigo.contains("System.err")
                                    || codigo.contains("printStackTrace(");
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    })
                    .map(Path::toString)
                    .toList();
        }

        assertTrue(infractores.isEmpty(), "Usa SLF4J en lugar de System.out en: " + infractores);
    }
}
