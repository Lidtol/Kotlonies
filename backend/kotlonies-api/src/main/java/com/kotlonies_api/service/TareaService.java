package com.kotlonies_api.service;

import com.kotlonies_api.dto.TareaRequest;
import com.kotlonies_api.dto.TareaResponse;
import com.kotlonies_api.exception.RecursoNoEncontradoException;
import com.kotlonies_api.exception.TransicionNoPermitidaException;
import com.kotlonies_api.model.Cat;
import com.kotlonies_api.model.Colony;
import com.kotlonies_api.model.EstadoTarea;
import com.kotlonies_api.model.Tarea;
import com.kotlonies_api.repository.CatRepository;
import com.kotlonies_api.repository.ColonyRepository;
import com.kotlonies_api.repository.TareaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class TareaService {

    private final TareaRepository tareaRepository;
    private final CatRepository catRepository;
    private final ColonyRepository colonyRepository;

    public TareaService(
        TareaRepository tareaRepository,
        CatRepository catRepository,
        ColonyRepository colonyRepository
    ) {
        this.tareaRepository = tareaRepository;
        this.catRepository = catRepository;
        this.colonyRepository = colonyRepository;
    }

    // Por defecto, de la más próxima a la más lejana (igual que antes).
    private static final Sort ORDEN_POR_DEFECTO = Sort.by("fechaHora").and(Sort.by("id"));
    private static final Set<String> ORDENABLES = Set.of("id", "titulo", "fechaHora", "estado");

    @Transactional(readOnly = true)
    public List<TareaResponse> findAll() {
        return buscar(null, null, Sort.unsorted());
    }

    /** Tareas que cumplen los filtros (null = sin filtrar), como lista completa. */
    @Transactional(readOnly = true)
    public List<TareaResponse> buscar(Boolean completada, Long colonyId, Sort orden) {
        return tareaRepository
            .findAll(TareaRepository.filtrar(completada, colonyId),
                Ordenacion.validar(orden, ORDEN_POR_DEFECTO, ORDENABLES))
            .stream()
            .map(TareaResponse::from)
            .toList();
    }

    /** Tareas que cumplen los filtros, una página cada vez. */
    @Transactional(readOnly = true)
    public Page<TareaResponse> buscar(Boolean completada, Long colonyId, Pageable pagina) {
        return tareaRepository
            .findAll(TareaRepository.filtrar(completada, colonyId),
                Ordenacion.validar(pagina, ORDEN_POR_DEFECTO, ORDENABLES))
            .map(TareaResponse::from);
    }

    @Transactional(readOnly = true)
    public TareaResponse findById(Long id) {
        return TareaResponse.from(findOrThrow(id));
    }

    @Transactional
    public TareaResponse create(TareaRequest request) {
        if (request.estado() != null && request.estado() != EstadoTarea.INICIAL) {
            throw new TransicionNoPermitidaException(
                "Una tarea nueva tiene que empezar en " + EstadoTarea.INICIAL
            );
        }

        Tarea tarea = new Tarea();
        tarea.setEstado(EstadoTarea.INICIAL);
        apply(tarea, request);
        return TareaResponse.from(tareaRepository.save(tarea));
    }

    @Transactional
    public TareaResponse update(Long id, TareaRequest request) {
        Tarea tarea = findOrThrow(id);
        if (request.estado() != null && !tarea.getEstado().puedePasarA(request.estado())) {
            throw new TransicionNoPermitidaException(
                "Una tarea no puede pasar de " + tarea.getEstado() + " a " + request.estado()
            );
        }
        apply(tarea, request);
        return TareaResponse.from(tarea);
    }

    @Transactional
    public TareaResponse completar(Long id, Boolean completada) {
        Tarea tarea = findOrThrow(id);
        EstadoTarea destino = Boolean.TRUE.equals(completada) ? EstadoTarea.COMPLETADA : EstadoTarea.PENDIENTE;

        // Completar una tarea completada (o reabrir una pendiente) no cambiaría
        // nada: suele indicar que el cliente tiene una versión vieja de la tarea.
        if (tarea.getEstado() == destino) {
            throw new TransicionNoPermitidaException("La tarea ya está " + destino);
        }
        tarea.setEstado(destino);
        return TareaResponse.from(tarea);
    }

    @Transactional
    public void delete(Long id) {
        tareaRepository.delete(findOrThrow(id));
    }

    private Tarea findOrThrow(Long id) {
        return tareaRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException(
                    "No se encontró ninguna tarea con ID " + id
            ));
    }

    private void apply(Tarea tarea, TareaRequest request) {
        tarea.setTitulo(request.titulo().trim());
        tarea.setDescripcion(request.descripcion() == null ? null : request.descripcion().trim());
        tarea.setTipo(request.tipo());
        tarea.setFechaHora(request.fechaHora());
        // Sin "estado" en el cuerpo se conserva el actual. Antes se ponía
        // PENDIENTE, y un PUT para corregir el título reabría la tarea completada.
        if (request.estado() != null) {
            tarea.setEstado(request.estado());
        }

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

        tarea.setCat(cat);
        tarea.setColony(colony);
    }
}
