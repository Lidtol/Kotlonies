package com.kotlonies_api.controller;

import com.kotlonies_api.dto.LoginRequest;
import com.kotlonies_api.dto.LoginResponse;
import com.kotlonies_api.model.Usuario;
import com.kotlonies_api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Autenticación", description = "Inicio y cierre de sesión")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Iniciar sesión", description = "Comprueba email y contraseña y crea la sesión (cookie JSESSIONID). Necesita el token CSRF.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión iniciada; devuelve los datos del usuario"),
            @ApiResponse(responseCode = "400", description = "Datos no válidos"),
            @ApiResponse(responseCode = "401", description = "Credenciales incorrectas o cuenta desactivada"),
            @ApiResponse(responseCode = "403", description = "Falta el token CSRF")
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        // 1. Comprobamos email y contraseña contra la base de datos (JPA + BCrypt).
        Usuario usuario = authService.validarCredenciales(
                request.email().trim(), request.password()
        );

        // 2. Creamos la autenticación con el rol del usuario (ROLE_ADMIN, ROLE_CUIDADOR...).
        var autenticacion = new UsernamePasswordAuthenticationToken(
                usuario.getEmail(),
                null,
                AuthorityUtils.createAuthorityList("ROLE_" + usuario.getRol())
        );

        // 3. Creamos o recuperamos la sesión y renovamos su identificador
        // para evitar ataques de Session Fixation.
        HttpSession session = httpRequest.getSession(true);
        httpRequest.changeSessionId();

        // 4. Guardamos el SecurityContext en la sesión: en las siguientes peticiones
        // Spring Security lo recupera a partir de la cookie JSESSIONID.
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacion);
        SecurityContextHolder.setContext(contexto);

        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                contexto
        );

        return ResponseEntity.ok(LoginResponse.from(usuario));
    }

    @Operation(summary = "Usuario de la sesión actual", description = "Devuelve el usuario autenticado. Lo usa el frontend al recargar la página.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correcto"),
            @ApiResponse(responseCode = "401", description = "No hay sesión iniciada")
    })
    @GetMapping("/sesion")
    public ResponseEntity<LoginResponse> sesion() {
        return ResponseEntity.ok(LoginResponse.from(authService.obtenerSesionActual()));
    }

    @Operation(summary = "Cerrar sesión", description = "Invalida la sesión actual.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Hecho, sin contenido")
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }
}
