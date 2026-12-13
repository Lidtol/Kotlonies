package com.kotlonies_api.service;

import com.kotlonies_api.exception.CredencialesInvalidasException;
import com.kotlonies_api.model.Usuario;
import com.kotlonies_api.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Hash BCrypt de una contraseña que no usa nadie. Sirve para comprobar
     * la contraseña también cuando el email no existe (ver validarCredenciales).
     * Se genera con el mismo PasswordEncoder para que tarde lo mismo.
     */
    private final String hashFicticio;

    public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.hashFicticio = passwordEncoder.encode("usuario-inexistente-" + System.nanoTime());
    }

    /**
     * Valida las credenciales contra la tabla de usuarios (ORM + BCrypt).
     * Primero comprobamos la contraseña y después si la cuenta está activa:
     * así solo se avisa de que una cuenta está desactivada a quien conoce
     * su contraseña, y no se revela qué correos existen.
     *
     * BCrypt es lento a propósito (~100 ms). Si solo lo ejecutáramos cuando
     * el email existe, la respuesta sería mucho más rápida para los correos
     * que no están registrados y un atacante podría averiguarlos midiendo
     * el tiempo. Por eso, si el email no existe, comparamos la contraseña
     * con un hash ficticio: las dos respuestas tardan lo mismo.
     */
    @Transactional(readOnly = true)
    public Usuario validarCredenciales(String email, String password) {
        Optional<Usuario> encontrado = repository.findByEmailIgnoreCase(email);

        String hash = encontrado.map(Usuario::getPasswordHash).orElse(hashFicticio);
        boolean passwordCorrecta = passwordEncoder.matches(password, hash);

        if (encontrado.isEmpty() || !passwordCorrecta) {
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos");
        }

        Usuario usuario = encontrado.get();

        if (!usuario.isActivo()) {
            throw new CredencialesInvalidasException(
                    "Esta cuenta está desactivada. Contacta con la administración."
            );
        }

        return usuario;
    }

    @Transactional(readOnly = true)
    public Usuario obtenerSesionActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();

        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new CredencialesInvalidasException("La sesión no es válida");
        }

        return repository.findByEmailIgnoreCase(autenticacion.getName())
                .orElseThrow(() ->
                        new CredencialesInvalidasException("La sesión ya no es válida")
                );
    }
}

