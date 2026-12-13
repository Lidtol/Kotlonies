
package com.kotlonies_api.controller;

import com.kotlonies_api.dto.CatRequest;
import com.kotlonies_api.dto.CatResponse;
import com.kotlonies_api.service.CatService;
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

@Tag(name = "Gatos", description = "Gatos de las colonias")
@RestController
@RequestMapping("/api/cats")
public class CatController {

    private final CatService catService;

    public CatController(CatService catService) {
        this.catService = catService;
    }

    // ADMIN, CUIDADOR y CONSULTA pueden consultar gatos.
    // Filtros opcionales: ?colonyId=3&status=EN_ADOPCION. Orden: ?sort=name,desc.
    // Con ?page= o ?size= devuelve una PaginaResponse; sin ellos, un array.
    @Operation(summary = "Listar gatos", description = "Roles: ADMIN, CUIDADOR y CONSULTA. Filtros opcionales: colonyId y status. Orden con sort. Con page o size devuelve una PaginaResponse; sin ellos, un array.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Parámetro mal formado u orden no permitido"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF")
    })
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<?> findAll(
            @RequestParam(required = false) Long colonyId,
            @RequestParam(required = false) String status,
            @ParameterObject Pageable pageable,
            HttpServletRequest request
    ) {
        if (Paginacion.solicitada(request)) {
            return ResponseEntity.ok(PaginaResponse.de(catService.buscar(colonyId, status, pageable)));
        }
        return ResponseEntity.ok(catService.buscar(colonyId, status, pageable.getSort()));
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
            @ApiResponse(responseCode = "201", description = "Creado. La cabecera Location apunta al recurso nuevo"),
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
        CatResponse creado = catService.create(request);
        return ResponseEntity.created(ubicacion(creado.id())).body(creado);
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
