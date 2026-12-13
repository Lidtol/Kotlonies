package com.kotlonies_api.controller;

import com.kotlonies_api.dto.TareaRequest;
import com.kotlonies_api.dto.TareaResponse;
import com.kotlonies_api.service.TareaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Tareas", description = "Tareas programadas de cuidado")
@RestController
@RequestMapping("/api/tareas")
public class TareaController {

    private final TareaService tareaService;

    public TareaController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    @Operation(summary = "Listar tareas", description = "Roles: ADMIN, CUIDADOR y CONSULTA. Ordenadas por fecha y hora.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF")
    })
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<List<TareaResponse>> findAll() {
        return ResponseEntity.ok(tareaService.findAll());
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

    @Operation(summary = "Crear una tarea", description = "Roles: ADMIN y CUIDADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado. La respuesta incluye el recurso nuevo"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El gato o la colonia no existen")
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<TareaResponse> create(@Valid @RequestBody TareaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tareaService.create(request));
    }

    @Operation(summary = "Modificar una tarea", description = "Roles: ADMIN y CUIDADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La tarea, el gato o la colonia no existen")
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
            @ApiResponse(responseCode = "404", description = "La tarea no existe")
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
