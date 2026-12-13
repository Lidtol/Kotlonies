
package com.kotlonies_api.controller;

import com.kotlonies_api.dto.CatRequest;
import com.kotlonies_api.dto.CatResponse;
import com.kotlonies_api.service.CatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Gatos", description = "Gatos de las colonias")
@RestController
@RequestMapping("/api/cats")
public class CatController {

    private final CatService catService;

    public CatController(CatService catService) {
        this.catService = catService;
    }

    // ADMIN, CUIDADOR y CONSULTA pueden consultar gatos.
    @Operation(summary = "Listar gatos", description = "Roles: ADMIN, CUIDADOR y CONSULTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF")
    })
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<List<CatResponse>> findAll() {
        return ResponseEntity.ok(catService.findAll());
    }

    @Operation(summary = "Consultar un gato", description = "Roles: ADMIN, CUIDADOR y CONSULTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "El id no es un número"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El gato no existe")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<CatResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(catService.findById(id));
    }

    // ADMIN y CUIDADOR pueden crear gatos.
    @Operation(summary = "Crear un gato", description = "Roles: ADMIN y CUIDADOR. Un gato EN_COLONIA debe tener colonia.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado. La respuesta incluye el recurso nuevo"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La colonia indicada no existe")
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<CatResponse> create(
            @Valid @RequestBody CatRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(catService.create(request));
    }

    // ADMIN y CUIDADOR pueden modificar gatos.
    @Operation(summary = "Modificar un gato", description = "Roles: ADMIN y CUIDADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El gato o la colonia no existen")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<CatResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CatRequest request
    ) {
        return ResponseEntity.ok(catService.update(id, request));
    }

    // Solo ADMIN puede eliminar gatos.
    @Operation(summary = "Eliminar un gato", description = "Roles: solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Hecho, sin contenido"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El gato no existe")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        catService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
