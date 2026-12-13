package com.kotlonies_api.model;

import java.util.Set;

/**
 * Estados de una tarea: PENDIENTE <──> COMPLETADA.
 *
 * Se puede completar y reabrir, pero toda tarea nueva empieza PENDIENTE y no
 * tiene sentido "completar" una tarea que ya está completada (ni reabrir una
 * pendiente): esas peticiones indican que el cliente tiene datos desactualizados.
 */
public enum EstadoTarea {
    PENDIENTE,
    COMPLETADA;

    /** Estado con el que se crea toda tarea. */
    public static final EstadoTarea INICIAL = PENDIENTE;

    public Set<EstadoTarea> siguientes() {
        return switch (this) {
            case PENDIENTE -> Set.of(COMPLETADA);
            case COMPLETADA -> Set.of(PENDIENTE);
        };
    }

    public boolean puedePasarA(EstadoTarea destino) {
        return this == destino || siguientes().contains(destino);
    }
}
