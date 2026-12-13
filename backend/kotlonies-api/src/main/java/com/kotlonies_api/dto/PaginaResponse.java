package com.kotlonies_api.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Página de resultados que devuelve la API cuando se pide ?page= o ?size=.
 *
 * Se usa un record propio en lugar de devolver el Page de Spring Data tal cual:
 * PageImpl no tiene un formato JSON estable (Spring lo desaconseja) y además
 * expondría detalles internos como el objeto Pageable.
 *
 * @param contenido      elementos de esta página (DTO, nunca entidades)
 * @param pagina         número de página, empezando en 0
 * @param tamanio        elementos por página pedidos
 * @param totalElementos elementos que cumplen los filtros en total
 * @param totalPaginas   número de páginas
 * @param primera        true si es la primera página
 * @param ultima         true si es la última página
 */
public record PaginaResponse<T>(
        List<T> contenido,
        int pagina,
        int tamanio,
        long totalElementos,
        int totalPaginas,
        boolean primera,
        boolean ultima
) {

    public static <T> PaginaResponse<T> de(Page<T> page) {
        return new PaginaResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
