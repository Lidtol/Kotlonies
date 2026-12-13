
package com.kotlonies_api.controller;

import com.kotlonies_api.dto.CatRequest;
import com.kotlonies_api.dto.CatResponse;
import com.kotlonies_api.service.CatService;
import com.kotlonies_api.dto.PaginaResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Pageable;


import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


import static com.kotlonies_api.controller.UbicacionRecurso.ubicacion;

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
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<?> findAll(
            @RequestParam(required = false) Long colonyId,
            @RequestParam(required = false) String status,
            Pageable pageable,
            HttpServletRequest request
    ) {
        if (Paginacion.solicitada(request)) {
            return ResponseEntity.ok(PaginaResponse.de(catService.buscar(colonyId, status, pageable)));
        }
        return ResponseEntity.ok(catService.buscar(colonyId, status, pageable.getSort()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR', 'CONSULTA')")
    public ResponseEntity<CatResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(catService.findById(id));
    }

    // ADMIN y CUIDADOR pueden crear gatos.
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<CatResponse> create(
            @Valid @RequestBody CatRequest request
    ) {
        CatResponse creado = catService.create(request);
        return ResponseEntity.created(ubicacion(creado.id())).body(creado);
    }

    // ADMIN y CUIDADOR pueden modificar gatos.
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUIDADOR')")
    public ResponseEntity<CatResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CatRequest request
    ) {
        return ResponseEntity.ok(catService.update(id, request));
    }

    // Solo ADMIN puede eliminar gatos.
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        catService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
