package com.kotlonies_api.service;

import com.kotlonies_api.dto.IncidenciaRequest;
import com.kotlonies_api.dto.IncidenciaResponse;
import com.kotlonies_api.exception.RecursoNoEncontradoException;
import com.kotlonies_api.exception.TransicionNoPermitidaException;
import com.kotlonies_api.model.Cat;
import com.kotlonies_api.model.Colony;
import com.kotlonies_api.model.EstadoIncidencia;
import com.kotlonies_api.model.Incidencia;
import com.kotlonies_api.model.PrioridadIncidencia;
import com.kotlonies_api.repository.CatRepository;
import com.kotlonies_api.repository.ColonyRepository;
import com.kotlonies_api.repository.IncidenciaRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class IncidenciaService {

    private final IncidenciaRepository incidenciaRepository;
    private final CatRepository catRepository;
    private final ColonyRepository colonyRepository;

    public IncidenciaService(
        IncidenciaRepository incidenciaRepository,
        CatRepository catRepository,
        ColonyRepository colonyRepository
    ) {
        this.incidenciaRepository = incidenciaRepository;
        this.catRepository = catRepository;
        this.colonyRepository = colonyRepository;
    }

    private static final Sort ORDEN_POR_DEFECTO = Sort.by("id");
    private static final Set<String> ORDENABLES =
        Set.of("id", "titulo", "fechaCreacion", "prioridad", "estado");

    @Transactional(readOnly = true)
    public List<IncidenciaResponse> findAll() {
        return buscar(null, null, null, Sort.unsorted());
    }

    /** Incidencias que cumplen los filtros (null = sin filtrar), como lista completa. */
    @Transactional(readOnly = true)
    public List<IncidenciaResponse> buscar(
        EstadoIncidencia estado, PrioridadIncidencia prioridad, Long colonyId, Sort orden
    ) {
        return incidenciaRepository
            .findAll(IncidenciaRepository.filtrar(estado, prioridad, colonyId),
                Ordenacion.validar(orden, ORDEN_POR_DEFECTO, ORDENABLES))
            .stream()
            .map(IncidenciaResponse::from)
            .toList();
    }

    /** Incidencias que cumplen los filtros, una página cada vez. */
    @Transactional(readOnly = true)
    public Page<IncidenciaResponse> buscar(
        EstadoIncidencia estado, PrioridadIncidencia prioridad, Long colonyId, Pageable pagina
    ) {
        return incidenciaRepository
            .findAll(IncidenciaRepository.filtrar(estado, prioridad, colonyId),
                Ordenacion.validar(pagina, ORDEN_POR_DEFECTO, ORDENABLES))
            .map(IncidenciaResponse::from);
    }

    @Transactional(readOnly = true)
    public IncidenciaResponse findById(Long id) {
        return IncidenciaResponse.from(findOrThrow(id));
    }

    @Transactional
    public IncidenciaResponse create(IncidenciaRequest request) {
        if (request.estado() != EstadoIncidencia.INICIAL) {
            throw new TransicionNoPermitidaException(
                "Una incidencia nueva tiene que empezar en " + EstadoIncidencia.INICIAL
            );
        }

        Incidencia incidencia = new Incidencia();

        apply(incidencia, request);

        return IncidenciaResponse.from(
            incidenciaRepository.save(incidencia)
        );
    }

    @Transactional
    public IncidenciaResponse update(Long id, IncidenciaRequest request) {
        Incidencia incidencia = findOrThrow(id);

        // Se comprueba antes de tocar nada: si el cambio de estado no está
        // permitido, la incidencia se queda exactamente como estaba.
        comprobarTransicion(incidencia.getEstado(), request.estado());

        apply(incidencia, request);

        return IncidenciaResponse.from(incidencia);
    }

    @Transactional
    public void delete(Long id) {
        incidenciaRepository.delete(findOrThrow(id));
    }

    /**
     * Las reglas de qué estado puede seguir a cuál están en el enum
     * EstadoIncidencia; aquí solo se aplican y se explica el error.
     */
    private void comprobarTransicion(EstadoIncidencia actual, EstadoIncidencia nuevo) {
        if (!actual.puedePasarA(nuevo)) {
            String posibles = actual.siguientes().isEmpty()
                ? "ninguno, es un estado final"
                : actual.siguientes().stream().map(Enum::name).sorted().toList().toString();
            throw new TransicionNoPermitidaException(
                "Una incidencia no puede pasar de " + actual + " a " + nuevo
                    + ". Estados posibles desde " + actual + ": " + posibles
            );
        }
    }

    private Incidencia findOrThrow(Long id) {
        return incidenciaRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException(
                    "No se encontró ninguna incidencia con ID " + id
            ));
    }

    private void apply(
        Incidencia incidencia,
        IncidenciaRequest request
    ) {
        incidencia.setTitulo(request.titulo().trim());
        incidencia.setDescripcion(request.descripcion().trim());
        incidencia.setTipo(request.tipo());
        incidencia.setPrioridad(request.prioridad());
        incidencia.setEstado(request.estado());

        Cat cat = request.catId() == null
            ? null
            : catRepository.findById(request.catId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                    "No se encontró ningún gato con ID " + request.catId()
                ));

        Colony colony = request.colonyId() == null
            ? null
            : colonyRepository.findById(request.colonyId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                    "No se encontró ninguna colonia con ID " + request.colonyId()
                ));

        incidencia.setCat(cat);
        incidencia.setColony(colony);
    }
}