package com.kotlonies_api.controller;

import com.kotlonies_api.model.Colony;
import com.kotlonies_api.model.EstadoTarea;
import com.kotlonies_api.model.Tarea;
import com.kotlonies_api.model.Usuario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TareaControllerIntegrationTest extends ControllerIntegrationTestSupport {

    @Test
    void completarSinCuerpo_marcaLaTareaComoCompletada() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-tarea-sin-cuerpo@kotlonies.test", "CUIDADOR", true);
        Tarea tarea = crearTarea(crearColonia("Colonia Tareas 1"), null, "Dar de comer");

        mockMvc.perform(patch("/api/tareas/{id}/completar", tarea.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"));
    }

    @Test
    void completarConFalse_vuelveAPendiente() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-tarea-false@kotlonies.test", "CUIDADOR", true);
        Tarea tarea = crearTarea(crearColonia("Colonia Tareas 2"), null, "Revisar comedero");
        tarea.setEstado(EstadoTarea.COMPLETADA);
        tareaRepository.save(tarea);

        mockMvc.perform(patch("/api/tareas/{id}/completar", tarea.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"completada\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }

    @Test
    void completarConNull_retorna400YNoCambiaLaTarea() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-tarea-null@kotlonies.test", "CUIDADOR", true);
        Colony colonia = crearColonia("Colonia Tareas 3");
        Tarea tarea = crearTarea(colonia, null, "Limpiar zona");
        tarea.setEstado(EstadoTarea.COMPLETADA);
        tareaRepository.save(tarea);

        mockMvc.perform(patch("/api/tareas/{id}/completar", tarea.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"completada\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Petición no válida"));

        assertEquals(EstadoTarea.COMPLETADA,
                tareaRepository.findById(tarea.getId()).orElseThrow().getEstado());
    }

    @Test
    void completarConCampoDesconocido_retorna400() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-tarea-campo@kotlonies.test", "CUIDADOR", true);
        Tarea tarea = crearTarea(crearColonia("Colonia Tareas 4"), null, "Poner agua");

        mockMvc.perform(patch("/api/tareas/{id}/completar", tarea.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"completed\":false}"))
                .andExpect(status().isBadRequest());

        assertEquals(EstadoTarea.PENDIENTE,
                tareaRepository.findById(tarea.getId()).orElseThrow().getEstado());
    }

    @Test
    void completarUnaTareaYaCompletada_retorna409() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-tarea-doble@kotlonies.test", "CUIDADOR", true);
        Tarea tarea = crearTarea(crearColonia("Colonia Tareas 5"), null, "Cambiar arena");
        tarea.setEstado(EstadoTarea.COMPLETADA);
        tareaRepository.save(tarea);

        mockMvc.perform(patch("/api/tareas/{id}/completar", tarea.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La tarea ya está COMPLETADA"));
    }

    @Test
    void crearTareaYaCompletada_retorna409() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-tarea-nueva@kotlonies.test", "CUIDADOR", true);

        mockMvc.perform(post("/api/tareas")
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"titulo\":\"Hecha\",\"tipo\":\"REVISION\","
                                + "\"fechaHora\":\"2030-01-01T10:00:00\",\"estado\":\"COMPLETADA\"}"))
                .andExpect(status().isConflict());

        assertEquals(0, tareaRepository.count());
    }

    @Test
    void editarTareaCompletadaSinEstado_laMantieneCompletada() throws Exception {
        Usuario cuidador = crearUsuario("cuidador-tarea-put@kotlonies.test", "CUIDADOR", true);
        Tarea tarea = crearTarea(crearColonia("Colonia Tareas 6"), null, "Titulo con erata");
        tarea.setEstado(EstadoTarea.COMPLETADA);
        tareaRepository.save(tarea);

        mockMvc.perform(put("/api/tareas/{id}", tarea.getId())
                        .with(user(cuidador.getEmail()).roles("CUIDADOR"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"titulo\":\"Título corregido\",\"tipo\":\"REVISION\","
                                + "\"fechaHora\":\"2030-01-01T10:00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"));
    }
}
