package com.kotlonies_api.repository;

import com.kotlonies_api.model.Colony;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ColonyRepositoryTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ColonyRepository colonyRepository;

    @Test
    void saveAndFindById_shouldPersistColony() {
        Colony colonia = new Colony("Colonia Norte", "Descripcion", "Sevilla", true);

        Colony guardada = colonyRepository.saveAndFlush(colonia);
        // Vaciar la caché de primer nivel: lo siguiente se lee de la base de datos
        entityManager.clear();
        Optional<Colony> encontrada = colonyRepository.findById(guardada.getId());

        assertThat(encontrada).isPresent();
        // Es otro objeto: se ha leído de la base de datos, no de la caché
        assertThat(encontrada.get()).isNotSameAs(guardada);
        assertThat(encontrada.get().getName()).isEqualTo("Colonia Norte");
        assertThat(encontrada.get().getLocation()).isEqualTo("Sevilla");
    }

    @Test
    void existsByNameIgnoreCase_shouldIgnoreCase() {
        colonyRepository.saveAndFlush(new Colony("Colonia Sur", "Desc", "Valencia", true));

        entityManager.clear();
        boolean existe = colonyRepository.existsByNameIgnoreCase("COLONIA SUR");

        assertThat(existe).isTrue();
    }

    @Test
    void delete_shouldRemoveColony() {
        Colony colonia = colonyRepository.saveAndFlush(new Colony("Colonia Borrar", "Desc", "Zaragoza", true));

        colonyRepository.delete(colonia);
        colonyRepository.flush();

        entityManager.clear();
        assertThat(colonyRepository.findById(colonia.getId())).isEmpty();
    }
}
