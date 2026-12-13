package com.kotlonies_api.controller;

import com.kotlonies_api.dto.IncidenciaRequest;
import com.kotlonies_api.dto.IncidenciaResponse;
import com.kotlonies_api.model.EstadoIncidencia;
import com.kotlonies_api.model.PrioridadIncidencia;
import com.kotlonies_api.service.IncidenciaService;
import com.kotlonies_api.dto.PaginaResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Pageable;


import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


import static com.kotlonies_api.controller.UbicacionRecurso.ubicacion;

@RestController
@RequestMapping("/api/incidencias")
public class IncidenciaController {

    private final IncidenciaService incidenciaService;

    public IncidenciaController(IncidenciaService incidenciaService) {
        this.incidenciaService = incidenciaService;
    }

    // Filtros opcionales: ?estado=ABIERTA&prioridad=ALTA&colonyId=3.
    // Con ?page= o ?size= devuelve una PaginaResponse; sin ellos, un array.
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<?> findAll(
        @RequestParam(required = false) EstadoIncidencia estado,
        @RequestParam(required = false) PrioridadIncidencia prioridad,
        @RequestParam(required = false) Long colonyId,
        Pageable pageable,
        HttpServletRequest request
    ) {
        if (Paginacion.solicitada(request)) {
            return ResponseEntity.ok(PaginaResponse.de(
                incidenciaService.buscar(estado, prioridad, colonyId, pageable)));
        }
        return ResponseEntity.ok(
            incidenciaService.buscar(estado, prioridad, colonyId, pageable.getSort()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<IncidenciaResponse> findById(
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(incidenciaService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<IncidenciaResponse> create(
        @Valid @RequestBody IncidenciaRequest request
    ) {
        IncidenciaResponse creada = incidenciaService.create(request);
        return ResponseEntity.created(ubicacion(creada.id())).body(creada);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<IncidenciaResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody IncidenciaRequest request
    ) {
        return ResponseEntity.ok(
            incidenciaService.update(id, request)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<Void> delete(
        @PathVariable Long id
    ) {
        incidenciaService.delete(id);
        return ResponseEntity.noContent().build();
    }
}