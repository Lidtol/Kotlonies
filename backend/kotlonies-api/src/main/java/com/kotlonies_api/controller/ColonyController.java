
package com.kotlonies_api.controller;

import com.kotlonies_api.dto.ColonyRequest;
import com.kotlonies_api.dto.ColonyResponse;
import com.kotlonies_api.service.ColonyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Colonias", description = "Colonias felinas")
@RestController
@RequestMapping("/api/colonies")
public class ColonyController {

    private final ColonyService service;

    public ColonyController(ColonyService service) {
        this.service = service;
    }

    // ADMIN, CUIDADOR y CONSULTA pueden consultar colonias.
    @Operation(summary = "Listar colonias", description = "Roles: ADMIN, CUIDADOR y CONSULTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF")
    })
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<List<ColonyResponse>> list() {
        return ResponseEntity.ok(service.list());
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
            @ApiResponse(responseCode = "201", description = "Creado. La respuesta incluye el recurso nuevo"),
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
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.create(request));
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
