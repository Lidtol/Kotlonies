package com.kotlonies_api.repository;

import com.kotlonies_api.model.Cat;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Repository
public interface CatRepository extends JpaRepository<Cat, Long>, JpaSpecificationExecutor<Cat> {

    /**
     * Filtro de los listados de gatos. Cada parámetro null se ignora, así que
     * filtrar(null, null) devuelve todos. Se construye con la Criteria API de JPA
     * para no tener un método distinto por cada combinación de filtros.
     */
    static Specification<Cat> filtrar(Long colonyId, String status) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (colonyId != null) {
                condiciones.add(cb.equal(root.get("colony").get("id"), colonyId));
            }
            if (status != null && !status.isBlank()) {
                condiciones.add(cb.equal(root.get("status"), status.trim().toUpperCase(Locale.ROOT)));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
