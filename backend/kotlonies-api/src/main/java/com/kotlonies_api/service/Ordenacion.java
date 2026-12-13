package com.kotlonies_api.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

/**
 * Comprueba el parámetro ?sort= de los listados.
 *
 * Solo se deja ordenar por una lista cerrada de atributos de cada entidad. Si
 * se pasara tal cual a JPA, un ?sort=loquesea daría un error 500, y un
 * ?sort=colony.name haría joins que nadie ha previsto.
 */
final class Ordenacion {

    private Ordenacion() {
    }

    /** Devuelve el orden pedido si es válido, o el orden por defecto si no se pidió ninguno. */
    static Sort validar(Sort pedido, Sort porDefecto, Set<String> permitidos) {
        if (pedido == null || pedido.isUnsorted()) {
            return porDefecto;
        }
        for (Sort.Order orden : pedido) {
            if (!permitidos.contains(orden.getProperty())) {
                throw new IllegalArgumentException(
                        "No se puede ordenar por \"" + orden.getProperty()
                                + "\". Valores permitidos: " + String.join(", ", permitidos.stream().sorted().toList()));
            }
        }
        return pedido;
    }

    /** Igual que validar(), conservando la página y el tamaño pedidos. */
    static Pageable validar(Pageable pedido, Sort porDefecto, Set<String> permitidos) {
        return PageRequest.of(
                pedido.getPageNumber(),
                pedido.getPageSize(),
                validar(pedido.getSort(), porDefecto, permitidos));
    }
}
