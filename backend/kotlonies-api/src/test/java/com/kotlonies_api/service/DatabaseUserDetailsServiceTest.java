package com.kotlonies_api.service;

import com.kotlonies_api.model.Usuario;
import com.kotlonies_api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseUserDetailsServiceTest {

    @Mock
    private UsuarioRepository repository;

    @InjectMocks
    private DatabaseUserDetailsService service;

    @Test
    void loadUserByUsername_conUsuarioActivo_devuelveUserDetailsConRolYHabilitado() {
        Usuario usuario = new Usuario(1L, "Ana", "ana@example.com", "hash", "CUIDADOR", true);
        when(repository.findByEmailIgnoreCase("ANA@example.com")).thenReturn(Optional.of(usuario));

        UserDetails detalles = service.loadUserByUsername("ANA@example.com");

        assertEquals("ana@example.com", detalles.getUsername());
        assertEquals("hash", detalles.getPassword());
        assertTrue(detalles.isEnabled());
        assertEquals(
                Set.of("ROLE_CUIDADOR"),
                detalles.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet())
        );
    }

    @Test
    void loadUserByUsername_conUsuarioDesactivado_devuelveUserDetailsDeshabilitado() {
        Usuario usuario = new Usuario(2L, "Luis", "luis@example.com", "hash", "CONSULTA", false);
        when(repository.findByEmailIgnoreCase("luis@example.com")).thenReturn(Optional.of(usuario));

        UserDetails detalles = service.loadUserByUsername("luis@example.com");

        assertFalse(detalles.isEnabled());
    }

    @Test
    void loadUserByUsername_conEmailInexistente_lanzaUsernameNotFound() {
        when(repository.findByEmailIgnoreCase("nadie@example.com")).thenReturn(Optional.empty());

        UsernameNotFoundException error = assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername("nadie@example.com")
        );
        assertTrue(error.getMessage().contains("nadie@example.com"));
    }
}
