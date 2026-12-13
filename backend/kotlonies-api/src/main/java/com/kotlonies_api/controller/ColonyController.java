
package com.kotlonies_api.controller;

import com.kotlonies_api.dto.ColonyRequest;
import com.kotlonies_api.dto.ColonyResponse;
import com.kotlonies_api.service.ColonyService;
import com.kotlonies_api.dto.PaginaResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Pageable;


import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;


import static com.kotlonies_api.controller.UbicacionRecurso.ubicacion;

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
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<?> list(
            @RequestParam(required = false) Boolean active,
            Pageable pageable,
            HttpServletRequest request
    ) {
        if (Paginacion.solicitada(request)) {
            return ResponseEntity.ok(PaginaResponse.de(service.buscar(active, pageable)));
        }
        return ResponseEntity.ok(service.buscar(active, pageable.getSort()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<ColonyResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    // ADMIN y CUIDADOR pueden crear colonias.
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
    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ColonyResponse> archive(@PathVariable Long id) {
        return ResponseEntity.ok(service.archive(id));
    }
}
