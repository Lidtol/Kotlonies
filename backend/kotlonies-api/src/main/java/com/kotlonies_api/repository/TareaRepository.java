package com.kotlonies_api.repository;

import com.kotlonies_api.model.EstadoTarea;
import com.kotlonies_api.model.Tarea;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public interface TareaRepository extends JpaRepository<Tarea, Long>, JpaSpecificationExecutor<Tarea> {

    List<Tarea> findAllByOrderByFechaHoraAsc();

    /**
     * Filtro de los listados de tareas. completada=true equivale a estado
     * COMPLETADA y false a PENDIENTE; null no filtra.
     */
    static Specification<Tarea> filtrar(Boolean completada, Long colonyId) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (completada != null) {
                condiciones.add(cb.equal(root.get("estado"),
                        completada ? EstadoTarea.COMPLETADA : EstadoTarea.PENDIENTE));
            }
            if (colonyId != null) {
                condiciones.add(cb.equal(root.get("colony").get("id"), colonyId));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
