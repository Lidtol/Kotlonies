
package com.kotlonies_api.config;

import com.kotlonies_api.model.Usuario;
import com.kotlonies_api.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * En cada petición autenticada vuelve a leer el usuario de la base de datos:
 * - Si se ha borrado o desactivado, invalida la sesión y responde 401.
 * - Si su rol ha cambiado, actualiza el rol guardado en la sesión, para que
 *   los permisos nuevos se apliquen ya, sin esperar a que cierre sesión.
 */
public class ActiveUserFilter extends OncePerRequestFilter {

    private final UsuarioRepository usuarioRepository;
    private final SecurityErrorHandler securityErrorHandler;

    public ActiveUserFilter(UsuarioRepository usuarioRepository,
                            SecurityErrorHandler securityErrorHandler) {
        this.usuarioRepository = usuarioRepository;
        this.securityErrorHandler = securityErrorHandler;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getServletPath();

        // Permitimos iniciar sesión o cerrar sesión normalmente.
        if (path.equals("/api/auth/login") ||
                path.equals("/api/auth/logout")) {
            filterChain.doFilter(request, response);
            return;
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // Solo comprobamos usuarios realmente autenticados.
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {

            String email = authentication.getName();

            Optional<Usuario> usuario =
                    usuarioRepository.findByEmailIgnoreCase(email);

            // Si el usuario ya no existe o está desactivado,
            // invalidamos su sesión.
            if (usuario.isEmpty() || !usuario.get().isActivo()) {

                SecurityContextHolder.clearContext();

                HttpSession session = request.getSession(false);

                if (session != null) {
                    session.invalidate();
                }

                securityErrorHandler.escribir(
                        request,
                        response,
                        HttpStatus.UNAUTHORIZED,
                        "Sesión no válida",
                        "La sesión ya no es válida. Inicia sesión nuevamente."
                );

                return;
            }

            // Si el rol de la base de datos no coincide con el de la sesión
            // (por ejemplo, un ADMIN al que han pasado a CONSULTA),
            // sustituimos la autenticación por una con el rol actual.
            actualizarRolSiHaCambiado(request, authentication, usuario.get());
        }

        filterChain.doFilter(request, response);
    }

    private void actualizarRolSiHaCambiado(
            HttpServletRequest request,
            Authentication authentication,
            Usuario usuario
    ) {
        List<GrantedAuthority> rolActual =
                AuthorityUtils.createAuthorityList("ROLE_" + usuario.getRol());

        Set<String> rolesEnSesion = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        if (rolesEnSesion.equals(AuthorityUtils.authorityListToSet(rolActual))) {
            return;
        }

        UsernamePasswordAuthenticationToken nuevaAutenticacion =
                new UsernamePasswordAuthenticationToken(
                        authentication.getPrincipal(), null, rolActual
                );

        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(nuevaAutenticacion);
        SecurityContextHolder.setContext(contexto);

        // Guardamos el contexto nuevo en la sesión para las siguientes peticiones.
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    contexto
            );
        }
    }
}
