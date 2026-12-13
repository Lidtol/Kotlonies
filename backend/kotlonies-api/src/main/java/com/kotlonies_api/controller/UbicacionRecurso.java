package com.kotlonies_api.controller;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Construye la cabecera Location de las respuestas 201 Created.
 *
 * Según HTTP, al crear un recurso hay que indicar dónde se puede consultar.
 * Se parte de la URL de la petición actual (p. ej. POST http://host/api/cats)
 * y se le añade el id: http://host/api/cats/7. Así no se escribe a mano ni el
 * host ni el prefijo de la ruta.
 */
final class UbicacionRecurso {

    private UbicacionRecurso() {
    }

    static URI ubicacion(Long id) {
        return ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}
