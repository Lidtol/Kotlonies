
package com.kotlonies_api.controller;

import com.kotlonies_api.dto.ColonyRequest;
import com.kotlonies_api.dto.ColonyResponse;
import com.kotlonies_api.service.ColonyService;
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
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;


import static com.kotlonies_api.controller.UbicacionRecurso.ubicacion;

@Tag(name = "Colonias", description = "Colonias felinas")
@RestController
@RequestMapping("/api/colonies")
public class ColonyController {

    private final ColonyService service;

    public ColonyController(ColonyService service) {
        this.service = service;
    }

    // ADMIN, CUIDADOR y CONSULTA pueden consultar colonias.
    // Filtro opcional: ?active=true (activas) o ?active=false (archivadas).
    // Con ?page= o ?size= devuelve una PaginaResponse; sin ellos, un array.
    @Operation(summary = "Listar colonias", description = "Roles: ADMIN, CUIDADOR y CONSULTA. Filtro opcional: active. Orden con sort. Con page o size devuelve una PaginaResponse; sin ellos, un array.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Parámetro mal formado u orden no permitido"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF")
    })
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<?> list(
            @RequestParam(required = false) Boolean active,
            @ParameterObject Pageable pageable,
            HttpServletRequest request
    ) {
        if (Paginacion.solicitada(request)) {
            return ResponseEntity.ok(PaginaResponse.de(service.buscar(active, pageable)));
        }
        return ResponseEntity.ok(service.buscar(active, pageable.getSort()));
    }

    @Operation(summary = "Consultar una colonia", description = "Roles: ADMIN, CUIDADOR y CONSULTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "El id no es un número"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La colonia no existe")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<ColonyResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    // ADMIN y CUIDADOR pueden crear colonias.
    @Operation(summary = "Crear una colonia", description = "Roles: ADMIN y CUIDADOR. El nombre no se puede repetir.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado. La cabecera Location apunta al recurso nuevo"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "409", description = "Ya existe una colonia con ese nombre")
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<ColonyResponse> create(
            @Valid @RequestBody ColonyRequest request
    ) {
        ColonyResponse creada = service.create(request);
        return ResponseEntity.created(ubicacion(creada.id())).body(creada);
    }

    // ADMIN y CUIDADOR pueden modificar colonias,
    // pero solo ADMIN puede cambiar el campo "active" (archivar o reactivar).
    @Operation(summary = "Modificar una colonia", description = "Roles: ADMIN y CUIDADOR. Solo ADMIN puede cambiar el campo active (archivar o reactivar).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "Rol sin permiso, falta CSRF o un CUIDADOR intenta cambiar active"),
            @ApiResponse(responseCode = "404", description = "La colonia no existe"),
            @ApiResponse(responseCode = "409", description = "Ya existe una colonia con ese nombre")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<ColonyResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ColonyRequest request,
            Authentication authentication
    ) {
        boolean esAdmin = authentication.getAuthorities().stream()
                .anyMatch(rol -> "ROLE_ADMIN".equals(rol.getAuthority()));
        return ResponseEntity.ok(service.update(id, request, esAdmin));
    }

    // Solo ADMIN puede archivar colonias.
    @Operation(summary = "Archivar una colonia", description = "Roles: solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La colonia no existe")
    })
    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ColonyResponse> archive(@PathVariable Long id) {
        return ResponseEntity.ok(service.archive(id));
    }
}
