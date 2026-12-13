
package com.kotlonies_api.controller;

import com.kotlonies_api.dto.UsuarioRequest;
import com.kotlonies_api.dto.UsuarioUpdateRequest;
import com.kotlonies_api.model.Usuario;
import com.kotlonies_api.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.kotlonies_api.controller.UbicacionRecurso.ubicacion;

@Tag(name = "Usuarios", description = "Gestión de usuarios (solo ADMIN)")
@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    record UsuarioPublico(
            Long id,
            String nombre,
            String email,
            String rol,
            boolean activo
    ) {
        static UsuarioPublico from(Usuario usuario) {
            return new UsuarioPublico(
                    usuario.getId(),
                    usuario.getNombre(),
                    usuario.getEmail(),
                    usuario.getRol(),
                    usuario.isActivo()
            );
        }
    }

    @Operation(summary = "Listar usuarios", description = "Roles: solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF")
    })
    @GetMapping
    public ResponseEntity<List<UsuarioPublico>> listar() {
        return ResponseEntity.ok(
                service.listar()
                        .stream()
                        .map(UsuarioPublico::from)
                        .toList()
        );
    }

    @Operation(summary = "Consultar un usuario", description = "Roles: solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "El id no es un número"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El usuario no existe")
    })
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioPublico> obtenerPorId(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                UsuarioPublico.from(service.obtenerPorId(id))
        );
    }

    @Operation(summary = "Crear un usuario", description = "Roles: solo ADMIN. La contraseña se guarda cifrada con BCrypt.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado. La cabecera Location apunta al recurso nuevo"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "409", description = "Ya existe un usuario con ese correo")
    })
    @PostMapping
    public ResponseEntity<UsuarioPublico> crear(
            @Valid @RequestBody UsuarioRequest request
    ) {
        Usuario creado = service.crear(request);

        return ResponseEntity
                .created(ubicacion(creado.getId()))
                .body(UsuarioPublico.from(creado));
    }

    @Operation(summary = "Modificar un usuario", description = "Roles: solo ADMIN. Un ADMIN no puede quitarse sus propios permisos ni dejar la aplicación sin administradores.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos o se quitaría el último ADMIN"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El usuario no existe"),
            @ApiResponse(responseCode = "409", description = "Ya existe otro usuario con ese correo")
    })
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioPublico> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateRequest request,
            Authentication authentication
    ) {
        Usuario actualizado = service.actualizar(
                id,
                request,
                authentication.getName()
        );

        return ResponseEntity.ok(UsuarioPublico.from(actualizado));
    }

    @Operation(summary = "Eliminar un usuario", description = "Roles: solo ADMIN. No se puede eliminar la propia cuenta ni el último ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Hecho, sin contenido"),
            @ApiResponse(responseCode = "400", description = "Es la propia cuenta o el último ADMIN"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El usuario no existe")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            Authentication authentication
    ) {
        service.eliminar(id, authentication.getName());

        return ResponseEntity.noContent().build();
    }
}
