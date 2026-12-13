
package com.kotlonies_api.service;

import com.kotlonies_api.dto.CatRequest;
import com.kotlonies_api.dto.CatResponse;
import com.kotlonies_api.exception.RecursoNoEncontradoException;
import com.kotlonies_api.model.Cat;
import com.kotlonies_api.model.Colony;
import com.kotlonies_api.repository.CatRepository;
import com.kotlonies_api.repository.ColonyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class CatService {

    private final CatRepository catRepository;
    private final ColonyRepository colonyRepository;

    private static final Set<String> VALID_STATUSES = Set.of(
            "EN_COLONIA",
            "EN_SEGUIMIENTO",
            "EN_ADOPCION"
    );

    public CatService(CatRepository catRepository, ColonyRepository colonyRepository) {
        this.catRepository = catRepository;
        this.colonyRepository = colonyRepository;
    }

    private static final Sort ORDEN_POR_DEFECTO = Sort.by("id");
    private static final Set<String> ORDENABLES = Set.of("id", "name", "status", "birthDate");

    @Transactional(readOnly = true)
    public List<CatResponse> findAll() {
        return buscar(null, null, Sort.unsorted());
    }

    /** Gatos que cumplen los filtros (null = sin filtrar), como lista completa. */
    @Transactional(readOnly = true)
    public List<CatResponse> buscar(Long colonyId, String status, Sort orden) {
        return catRepository
                .findAll(CatRepository.filtrar(colonyId, status),
                        Ordenacion.validar(orden, ORDEN_POR_DEFECTO, ORDENABLES))
                .stream().map(CatResponse::from).toList();
    }

    /** Gatos que cumplen los filtros, una página cada vez. */
    @Transactional(readOnly = true)
    public Page<CatResponse> buscar(Long colonyId, String status, Pageable pagina) {
        return catRepository
                .findAll(CatRepository.filtrar(colonyId, status),
                        Ordenacion.validar(pagina, ORDEN_POR_DEFECTO, ORDENABLES))
                .map(CatResponse::from);
    }

    @Transactional(readOnly = true)
    public CatResponse findById(Long id) {
        return CatResponse.from(findOrThrow(id));
    }

    @Transactional
    public CatResponse create(CatRequest request) {
        Cat cat = new Cat();
        apply(cat, request);
        return CatResponse.from(catRepository.save(cat));
    }

    @Transactional
    public CatResponse update(Long id, CatRequest request) {
        Cat cat = findOrThrow(id);
        apply(cat, request);
        return CatResponse.from(cat);
    }

    @Transactional
    public void delete(Long id) {
        catRepository.delete(findOrThrow(id));
    }

    private Cat findOrThrow(Long id) {
        return catRepository.findById(id).orElseThrow(() ->
                new RecursoNoEncontradoException(
                        "No se encontró ningún gato con ID " + id
                ));
    }

    private void apply(Cat cat, CatRequest request) {

        String status = normalizeStatus(request.getStatus());

        validateBusinessRules(status, request.getColonyId());

        cat.setName(request.getName());
        cat.setSex(request.getSex() == null
                ? null
                : request.getSex().toUpperCase(Locale.ROOT));
        cat.setBirthDate(parseDate(request.getBirthDate()));
        cat.setColor(request.getColor());
        cat.setStatus(status);
        cat.setNeutered(request.getNeutered());
        cat.setIdentified(request.getIdentified());
        cat.setObservations(request.getObservations());

        if (request.getColonyId() == null) {
            cat.setColony(null);
        } else {
            Colony colony = colonyRepository.findById(request.getColonyId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No se encontró ninguna colonia con ID " + request.getColonyId()
                    ));

            cat.setColony(colony);
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException(
                    "El estado del gato es obligatorio"
            );
        }

        return status.trim().toUpperCase(Locale.ROOT);
    }

    private void validateBusinessRules(String status, Long colonyId) {

        if (!VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Estado del gato no válido: " + status
            );
        }

        if ("EN_COLONIA".equals(status) && colonyId == null) {
            throw new IllegalArgumentException(
                    "Un gato con estado EN_COLONIA debe tener una colonia asignada"
            );
        }
    }

    private LocalDate parseDate(String value) {
        if (value == null) {
            return null;
        }

        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "La fecha de nacimiento no es válida"
            );
        }
    }
}
