package com.kotlonies_api.repository;

import com.kotlonies_api.model.Tarea;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TareaRepository extends JpaRepository<Tarea, Long> {

    /**
     * Calendario de tareas con su gato y su colonia en una sola consulta
     * (LEFT JOIN), en lugar de una consulta extra por cada gato y colonia (N+1).
     */
    @EntityGraph(attributePaths = {"cat", "colony"})
    List<Tarea> findAllByOrderByFechaHoraAsc();
}
