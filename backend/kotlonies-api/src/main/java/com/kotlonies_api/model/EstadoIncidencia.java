package com.kotlonies_api.model;

import java.util.Set;

/**
 * Estados de una incidencia y transiciones permitidas entre ellos:
 *
 *   ABIERTA ──> EN_PROCESO ──> RESUELTA ──> CERRADA
 *      └────────────────────────^   │
 *                 EN_PROCESO <──────┘  (reabrir si el problema vuelve)
 *
 * CERRADA es un estado final. Quedarse en el mismo estado siempre está
 * permitido, para poder editar el título o la descripción sin cambiarlo.
 */
public enum EstadoIncidencia {
    ABIERTA,
    EN_PROCESO,
    RESUELTA,
    CERRADA;

    /** Estado con el que se crea toda incidencia. */
    public static final EstadoIncidencia INICIAL = ABIERTA;

    /** Estados a los que se puede pasar desde este. */
    public Set<EstadoIncidencia> siguientes() {
        return switch (this) {
            case ABIERTA -> Set.of(EN_PROCESO, RESUELTA);
            case EN_PROCESO -> Set.of(RESUELTA);
            case RESUELTA -> Set.of(CERRADA, EN_PROCESO);
            case CERRADA -> Set.of();
        };
    }

    public boolean puedePasarA(EstadoIncidencia destino) {
        return this == destino || siguientes().contains(destino);
    }
}
