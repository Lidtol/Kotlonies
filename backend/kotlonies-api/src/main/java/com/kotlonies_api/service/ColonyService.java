package com.kotlonies_api.service;

import com.kotlonies_api.dto.ColonyRequest;
import com.kotlonies_api.dto.ColonyResponse;
import com.kotlonies_api.exception.ColonyNotFoundException;
import com.kotlonies_api.exception.DuplicateColonyNameException;
import com.kotlonies_api.model.Colony;
import com.kotlonies_api.repository.ColonyRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class ColonyService {

    private final ColonyRepository repository;

    public ColonyService(ColonyRepository repository) {
        this.repository = repository;
    }

    private static final Sort ORDEN_POR_DEFECTO = Sort.by("id");
    private static final Set<String> ORDENABLES = Set.of("id", "name", "location");

    @Transactional(readOnly = true)
    public List<ColonyResponse> list() {
        return buscar(null, Sort.unsorted());
    }

    /** Colonias filtradas por activa/archivada (null = todas), como lista completa. */
    @Transactional(readOnly = true)
    public List<ColonyResponse> buscar(Boolean active, Sort orden) {
        return repository
                .findAll(ColonyRepository.filtrar(active),
                        Ordenacion.validar(orden, ORDEN_POR_DEFECTO, ORDENABLES))
                .stream().map(this::toResponse).toList();
    }

    /** Colonias filtradas, una página cada vez. */
    @Transactional(readOnly = true)
    public Page<ColonyResponse> buscar(Boolean active, Pageable pagina) {
        return repository
                .findAll(ColonyRepository.filtrar(active),
                        Ordenacion.validar(pagina, ORDEN_POR_DEFECTO, ORDENABLES))
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ColonyResponse getById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public ColonyResponse create(ColonyRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw new DuplicateColonyNameException(name);
        }
        boolean active = request.active() == null || request.active();
        Colony colony = new Colony(name, request.description(), request.location().trim(), active);
        return toResponse(repository.save(colony));
    }

    /**
     * Actualiza los datos de una colonia.
     *
     * Archivar o reactivar una colonia es una acción reservada a ADMIN
     * (igual que PATCH /archive). Por eso, si quien llama no puede cambiar
     * el estado y el campo "active" del cuerpo es distinto del actual,
     * se rechaza con 403 en lugar de aplicarlo en silencio.
     *
     * @param puedeCambiarEstado true si el usuario autenticado es ADMIN
     */
    @Transactional
    public ColonyResponse update(Long id, ColonyRequest request, boolean puedeCambiarEstado) {
        Colony colony = findOrThrow(id);
        boolean cambiaEstado = request.active() != null && request.active() != colony.isActive();
        if (cambiaEstado && !puedeCambiarEstado) {
            throw new AccessDeniedException("Solo un ADMIN puede archivar o reactivar colonias");
        }
        String name = request.name().trim();
        if (!colony.getName().equalsIgnoreCase(name) && repository.existsByNameIgnoreCase(name)) {
            throw new DuplicateColonyNameException(name);
        }
        colony.setName(name);
        colony.setDescription(request.description());
        colony.setLocation(request.location().trim());
        if (request.active() != null) {
            colony.setActive(request.active());
        }
        return toResponse(colony);
    }

    @Transactional
    public ColonyResponse archive(Long id) {
        Colony colony = findOrThrow(id);
        colony.setActive(false);
        return toResponse(colony);
    }

    private Colony findOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new ColonyNotFoundException(id));
    }

    private ColonyResponse toResponse(Colony colony) {
        return new ColonyResponse(
                colony.getId(),
                colony.getName(),
                colony.getDescription(),
                colony.getLocation(),
                colony.isActive()
        );
    }
}