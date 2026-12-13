package com.kotlonies_api.repository;

import com.kotlonies_api.model.Cat;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CatRepository extends JpaRepository<Cat, Long> {

    /**
     * Listado de gatos con su colonia en una sola consulta (LEFT JOIN).
     * Sin el EntityGraph, CatResponse.from() pedía la colonia de cada gato
     * por separado: 1 consulta para la lista + 1 por cada colonia (N+1).
     */
    @Override
    @EntityGraph(attributePaths = "colony")
    List<Cat> findAll();
}