package com.kotlonies_api.repository;

import com.kotlonies_api.model.EstadoIncidencia;
import com.kotlonies_api.model.Incidencia;
import com.kotlonies_api.model.PrioridadIncidencia;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public interface IncidenciaRepository extends JpaRepository<Incidencia, Long>, JpaSpecificationExecutor<Incidencia> {

    /** Filtro de los listados de incidencias. Cada parámetro null se ignora. */
    static Specification<Incidencia> filtrar(
            EstadoIncidencia estado, PrioridadIncidencia prioridad, Long colonyId) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (estado != null) {
                condiciones.add(cb.equal(root.get("estado"), estado));
            }
            if (prioridad != null) {
                condiciones.add(cb.equal(root.get("prioridad"), prioridad));
            }
            if (colonyId != null) {
                condiciones.add(cb.equal(root.get("colony").get("id"), colonyId));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
