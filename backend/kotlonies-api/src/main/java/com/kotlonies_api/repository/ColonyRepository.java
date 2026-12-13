package com.kotlonies_api.repository;

import com.kotlonies_api.model.Colony;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface ColonyRepository extends JpaRepository<Colony, Long>, JpaSpecificationExecutor<Colony> {

    boolean existsByNameIgnoreCase(String name);

    /** Filtro de los listados de colonias. active null = todas. */
    static Specification<Colony> filtrar(Boolean active) {
        return (root, query, cb) -> active == null
                ? cb.conjunction()
                : cb.equal(root.get("active"), active);
    }
}
