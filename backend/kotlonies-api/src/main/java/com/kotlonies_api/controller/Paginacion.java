package com.kotlonies_api.controller;

import jakarta.servlet.http.HttpServletRequest;

/**
 * La paginación de los listados es opcional para no romper el frontend, que
 * espera un array. Solo se devuelve una página (PaginaResponse) cuando el
 * cliente la pide de forma explícita con ?page= o ?size=.
 */
final class Paginacion {

    private Paginacion() {
    }

    static boolean solicitada(HttpServletRequest request) {
        return request.getParameter("page") != null || request.getParameter("size") != null;
    }
}
