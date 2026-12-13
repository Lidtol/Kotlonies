package com.kotlonies_api.controller;

import com.kotlonies_api.dto.TareaRequest;
import com.kotlonies_api.dto.TareaResponse;
import com.kotlonies_api.service.TareaService;
import com.kotlonies_api.dto.PaginaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springdoc.core.annotations.ParameterObject;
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

@Tag(name = "Tareas", description = "Tareas programadas de cuidado")
@RestController
@RequestMapping("/api/tareas")
public class TareaController {

    private final TareaService tareaService;

    public TareaController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    // Filtros opcionales: ?completada=true (hechas) o false (pendientes), ?colonyId=3.
    // Con ?page= o ?size= devuelve una PaginaResponse; sin ellos, un array.
    @Operation(summary = "Listar tareas", description = "Roles: ADMIN, CUIDADOR y CONSULTA. Por defecto, ordenadas por fecha y hora. Filtros opcionales: completada y colonyId. Con page o size devuelve una PaginaResponse; sin ellos, un array.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Parámetro mal formado u orden no permitido"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF")
    })
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<?> findAll(
        @RequestParam(required = false) Boolean completada,
        @RequestParam(required = false) Long colonyId,
        @ParameterObject Pageable pageable,
        HttpServletRequest request
    ) {
        if (Paginacion.solicitada(request)) {
            return ResponseEntity.ok(PaginaResponse.de(tareaService.buscar(completada, colonyId, pageable)));
        }
        return ResponseEntity.ok(tareaService.buscar(completada, colonyId, pageable.getSort()));
    }

    @Operation(summary = "Consultar una tarea", description = "Roles: ADMIN, CUIDADOR y CONSULTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "El id no es un número"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La tarea no existe")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<TareaResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(tareaService.findById(id));
    }

    @Operation(summary = "Crear una tarea", description = "Roles: ADMIN y CUIDADOR. Toda tarea nueva empieza PENDIENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado. La cabecera Location apunta al recurso nuevo"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El gato o la colonia no existen"),
            @ApiResponse(responseCode = "409", description = "Se ha pedido crearla ya COMPLETADA")
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<TareaResponse> create(@Valid @RequestBody TareaRequest request) {
        TareaResponse creada = tareaService.create(request);
        return ResponseEntity.created(ubicacion(creada.id())).body(creada);
    }

    @Operation(summary = "Modificar una tarea", description = "Roles: ADMIN y CUIDADOR. Sin estado en el cuerpo se conserva el actual.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La tarea, el gato o la colonia no existen"),
            @ApiResponse(responseCode = "409", description = "Cambio de estado no permitido")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<TareaResponse> update(@PathVariable Long id, @Valid @RequestBody TareaRequest request) {
        return ResponseEntity.ok(tareaService.update(id, request));
    }

    @Operation(summary = "Marcar una tarea como completada o pendiente", description = "Roles: ADMIN y CUIDADOR. Sin cuerpo la marca como completada; con {\"completada\": false} la reabre.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "El cuerpo tiene campos desconocidos o completada no es true/false"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La tarea no existe"),
            @ApiResponse(responseCode = "409", description = "La tarea ya está en ese estado")
    })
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

    @Operation(summary = "Eliminar una tarea", description = "Roles: ADMIN y CUIDADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Hecho, sin contenido"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La tarea no existe")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        tareaService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
