package com.kotlonies_api.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * El texto anotado debe ser una fecha real con formato AAAA-MM-DD que no esté
 * en el futuro (hoy sí se acepta). null se considera válido: para hacerlo
 * obligatorio se combina con @NotNull.
 *
 * Las anotaciones estándar no sirven aquí: @Past y @PastOrPresent solo
 * funcionan con tipos de fecha (LocalDate...), no con String, y @Pattern
 * comprueba la forma pero acepta fechas imposibles como 2024-02-30.
 *
 * La lógica está en FechaPasadaValidator, que Bean Validation ejecuta cuando
 * el controlador recibe un @Valid @RequestBody.
 */
@Documented
@Constraint(validatedBy = FechaPasadaValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface FechaPasada {

    String message() default "Debe ser una fecha válida con formato AAAA-MM-DD y no puede ser futura";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
