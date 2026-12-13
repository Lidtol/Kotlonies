package com.kotlonies_api.controller;

import com.kotlonies_api.dto.TareaRequest;
import com.kotlonies_api.dto.TareaResponse;
import com.kotlonies_api.service.TareaService;
import com.kotlonies_api.dto.PaginaResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Pageable;

import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static com.kotlonies_api.controller.UbicacionRecurso.ubicacion;

@RestController
@RequestMapping("/api/tareas")
public class TareaController {

    private final TareaService tareaService;

    public TareaController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    // Filtros opcionales: ?completada=true (hechas) o false (pendientes), ?colonyId=3.
    // Con ?page= o ?size= devuelve una PaginaResponse; sin ellos, un array.
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<?> findAll(
        @RequestParam(required = false) Boolean completada,
        @RequestParam(required = false) Long colonyId,
        Pageable pageable,
        HttpServletRequest request
    ) {
        if (Paginacion.solicitada(request)) {
            return ResponseEntity.ok(PaginaResponse.de(tareaService.buscar(completada, colonyId, pageable)));
        }
        return ResponseEntity.ok(tareaService.buscar(completada, colonyId, pageable.getSort()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<TareaResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(tareaService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<TareaResponse> create(@Valid @RequestBody TareaRequest request) {
        TareaResponse creada = tareaService.create(request);
        return ResponseEntity.created(ubicacion(creada.id())).body(creada);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<TareaResponse> update(@PathVariable Long id, @Valid @RequestBody TareaRequest request) {
        return ResponseEntity.ok(tareaService.update(id, request));
    }

    @PatchMapping("/{id}/completar")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<TareaResponse> completar(
        @PathVariable Long id,
        @RequestBody(required = false) Map<String, Boolean> body
    ) {
        // Sin cuerpo, o con un cuerpo vacío {}, se marca como completada.
        if (body == null || body.isEmpty()) {
            return ResponseEntity.ok(tareaService.completar(id, true));
        }

        // Con cuerpo, solo se admite "completada" y debe ser true o false.
        // Antes {"completada": null} dejaba la tarea PENDIENTE sin avisar y
        // {"completed": false} la marcaba como COMPLETADA.
        if (body.size() != 1 || !body.containsKey("completada")) {
            throw new IllegalArgumentException("El cuerpo solo puede tener el campo \"completada\"");
        }
        Boolean completada = body.get("completada");
        if (completada == null) {
            throw new IllegalArgumentException("\"completada\" debe ser true o false");
        }
        return ResponseEntity.ok(tareaService.completar(id, completada));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        tareaService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
