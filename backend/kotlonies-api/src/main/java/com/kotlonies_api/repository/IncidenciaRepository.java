package com.kotlonies_api.repository;

import com.kotlonies_api.model.Incidencia;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncidenciaRepository extends JpaRepository<Incidencia, Long> {

    /**
     * Listado de incidencias con su gato y su colonia en una sola consulta
     * (LEFT JOIN), en lugar de una consulta extra por cada uno (N+1).
     */
    @Override
    @EntityGraph(attributePaths = {"cat", "colony"})
    List<Incidencia> findAll();
}