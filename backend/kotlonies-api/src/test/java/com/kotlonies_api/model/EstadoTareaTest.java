package com.kotlonies_api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EstadoTareaTest {

    @Test
    void unaTareaSePuedeCompletarYReabrir() {
        assertThat(EstadoTarea.PENDIENTE.puedePasarA(EstadoTarea.COMPLETADA)).isTrue();
        assertThat(EstadoTarea.COMPLETADA.puedePasarA(EstadoTarea.PENDIENTE)).isTrue();
    }

    @Test
    void todaTareaEmpiezaPendiente() {
        assertThat(EstadoTarea.INICIAL).isEqualTo(EstadoTarea.PENDIENTE);
    }
}
