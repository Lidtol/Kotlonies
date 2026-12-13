
package com.kotlonies_api.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.kotlonies_api.validation.FechaPasada;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear o modificar un gato.
 *
 * El nombre es opcional a propósito: en una colonia hay gatos que todavía
 * no tienen nombre (el formulario dice "Vacío si aún no tiene"). Lo que no
 * se permite es mandar un campo que no existe: antes {"nombre": "Milo"}
 * se ignoraba en silencio y se creaba un gato sin nombre con un 201.
 */
public class CatRequest {

    @Size(max = 100, message = "Name cannot exceed 100 characters")
    @Pattern(
        regexp = ".*\\S.*",
        message = "Name cannot be blank"
    )
    private String name;

    @Pattern(
        regexp = "(?i)^(MALE|FEMALE|UNKNOWN)$",
        message = "Sex must be MALE, FEMALE or UNKNOWN"
    )
    private String sex;

    // Validador propio: fecha real (no 2024-02-30) con formato AAAA-MM-DD y no futura.
    @FechaPasada(message = "La fecha de nacimiento debe tener formato AAAA-MM-DD, existir y no ser futura")
    private String birthDate;

    @Size(max = 100, message = "Color cannot exceed 100 characters")
    private String color;

    @NotBlank(message = "Status is required")
    @Size(max = 30, message = "Status cannot exceed 30 characters")
    private String status;

    private Boolean neutered;

    private Boolean identified;

    @Positive(message = "Colony ID must be positive")
    private Long colonyId;

    @Size(max = 1000, message = "Observations cannot exceed 1000 characters")
    private String observations;

    public CatRequest() {
    }

    /**
     * Jackson llama a este método con cada campo del JSON que no corresponde
     * a ningún atributo. Lanzar una excepción aquí hace que Spring responda
     * 400 en lugar de ignorar el campo (por ejemplo, una errata en "name").
     */
    @JsonAnySetter
    public void rechazarCampoDesconocido(String campo, Object valor) {
        throw new IllegalArgumentException("Campo desconocido: " + campo);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public String getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(String birthDate) {
        this.birthDate = birthDate;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getNeutered() {
        return neutered;
    }

    public void setNeutered(Boolean neutered) {
        this.neutered = neutered;
    }

    public Boolean getIdentified() {
        return identified;
    }

    public void setIdentified(Boolean identified) {
        this.identified = identified;
    }

    public Long getColonyId() {
        return colonyId;
    }

    public void setColonyId(Long colonyId) {
        this.colonyId = colonyId;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }
}
