package com.kotlonies_api.controller;

import com.kotlonies_api.dto.IncidenciaRequest;
import com.kotlonies_api.dto.IncidenciaResponse;
import com.kotlonies_api.model.EstadoIncidencia;
import com.kotlonies_api.model.PrioridadIncidencia;
import com.kotlonies_api.service.IncidenciaService;
import com.kotlonies_api.dto.PaginaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;


import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


import static com.kotlonies_api.controller.UbicacionRecurso.ubicacion;

@Tag(name = "Incidencias", description = "Incidencias de salud, alimentación, etc.")
@RestController
@RequestMapping("/api/incidencias")
public class IncidenciaController {

    private final IncidenciaService incidenciaService;

    public IncidenciaController(IncidenciaService incidenciaService) {
        this.incidenciaService = incidenciaService;
    }

    // Filtros opcionales: ?estado=ABIERTA&prioridad=ALTA&colonyId=3.
    // Con ?page= o ?size= devuelve una PaginaResponse; sin ellos, un array.
    @Operation(summary = "Listar incidencias", description = "Roles: ADMIN, CUIDADOR y CONSULTA. Filtros opcionales: estado, prioridad y colonyId. Orden con sort. Con page o size devuelve una PaginaResponse; sin ellos, un array.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Parámetro mal formado u orden no permitido"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF")
    })
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<?> findAll(
        @RequestParam(required = false) EstadoIncidencia estado,
        @RequestParam(required = false) PrioridadIncidencia prioridad,
        @RequestParam(required = false) Long colonyId,
        @ParameterObject Pageable pageable,
        HttpServletRequest request
    ) {
        if (Paginacion.solicitada(request)) {
            return ResponseEntity.ok(PaginaResponse.de(
                incidenciaService.buscar(estado, prioridad, colonyId, pageable)));
        }
        return ResponseEntity.ok(
            incidenciaService.buscar(estado, prioridad, colonyId, pageable.getSort()));
    }

    @Operation(summary = "Consultar una incidencia", description = "Roles: ADMIN, CUIDADOR y CONSULTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "El id no es un número"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La incidencia no existe")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<IncidenciaResponse> findById(
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(incidenciaService.findById(id));
    }

    @Operation(summary = "Crear una incidencia", description = "Roles: ADMIN y CUIDADOR. Toda incidencia nueva empieza en ABIERTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado. La cabecera Location apunta al recurso nuevo"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El gato o la colonia no existen"),
            @ApiResponse(responseCode = "409", description = "El estado inicial no es ABIERTA")
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<IncidenciaResponse> create(
        @Valid @RequestBody IncidenciaRequest request
    ) {
        IncidenciaResponse creada = incidenciaService.create(request);
        return ResponseEntity.created(ubicacion(creada.id())).body(creada);
    }

    @Operation(summary = "Modificar una incidencia", description = "Roles: ADMIN y CUIDADOR. Cambios de estado permitidos: ABIERTA a EN_PROCESO o RESUELTA, EN_PROCESO a RESUELTA, RESUELTA a CERRADA o EN_PROCESO. CERRADA es final.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La incidencia, el gato o la colonia no existen"),
            @ApiResponse(responseCode = "409", description = "Cambio de estado no permitido")
    })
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

    @Operation(summary = "Eliminar una incidencia", description = "Roles: ADMIN y CUIDADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Hecho, sin contenido"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La incidencia no existe")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<Void> delete(
        @PathVariable Long id
    ) {
        incidenciaService.delete(id);
        return ResponseEntity.noContent().build();
    }
}