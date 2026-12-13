package com.kotlonies_api.service;

import com.kotlonies_api.model.Cat;
import com.kotlonies_api.model.Colony;
import com.kotlonies_api.model.Incidencia;
import com.kotlonies_api.model.PrioridadIncidencia;
import com.kotlonies_api.model.Tarea;
import com.kotlonies_api.model.TipoIncidencia;
import com.kotlonies_api.model.TipoTarea;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba que los listados no tienen el problema N+1: con 3 colonias
 * distintas, cada listado tiene que resolverse con UNA sola consulta SQL.
 * Sin @EntityGraph en los repositorios se ven 4 consultas en gatos
 * (1 + 3 colonias) y 7 en tareas e incidencias (1 + 3 gatos + 3 colonias).
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@ActiveProfiles("test")
@Transactional
class ListadosSinN1Test {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CatService catService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private IncidenciaService incidenciaService;

    private Statistics statistics;

    @BeforeEach
    void crearDatos() {
        for (int i = 1; i <= 3; i++) {
            Colony colonia = new Colony("Colonia N1 " + i, "Desc", "Ciudad " + i, true);
            entityManager.persist(colonia);

            Cat gato = new Cat();
            gato.setName("Gato N1 " + i);
            gato.setStatus("EN_COLONIA");
            gato.setColony(colonia);
            entityManager.persist(gato);

            Tarea tarea = new Tarea();
            tarea.setTitulo("Tarea N1 " + i);
            tarea.setTipo(TipoTarea.REVISION);
            tarea.setFechaHora(LocalDateTime.of(2026, 12, i, 10, 0));
            tarea.setCat(gato);
            tarea.setColony(colonia);
            entityManager.persist(tarea);

            Incidencia incidencia = new Incidencia();
            incidencia.setTitulo("Incidencia N1 " + i);
            incidencia.setDescripcion("Desc");
            incidencia.setTipo(TipoIncidencia.SALUD);
            incidencia.setPrioridad(PrioridadIncidencia.MEDIA);
            incidencia.setCat(gato);
            incidencia.setColony(colonia);
            entityManager.persist(incidencia);
        }

        // Vaciar la caché de primer nivel: si no, las colonias y gatos ya
        // estarían en memoria y no se vería ninguna consulta extra.
        entityManager.flush();
        entityManager.clear();

        statistics = entityManager.getEntityManagerFactory()
                .unwrap(SessionFactory.class)
                .getStatistics();
        statistics.clear();
    }

    @Test
    void listadoDeGatos_haceUnaSolaConsulta() {
        var gatos = catService.findAll();

        assertThat(gatos).hasSize(3).allSatisfy(g -> assertThat(g.colonyName()).startsWith("Colonia N1"));
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void listadoDeTareas_haceUnaSolaConsulta() {
        var tareas = tareaService.findAll();

        assertThat(tareas).hasSize(3).allSatisfy(t -> {
            assertThat(t.catName()).startsWith("Gato N1");
            assertThat(t.colonyName()).startsWith("Colonia N1");
        });
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void listadoDeIncidencias_haceUnaSolaConsulta() {
        var incidencias = incidenciaService.findAll();

        assertThat(incidencias).hasSize(3);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }
}
