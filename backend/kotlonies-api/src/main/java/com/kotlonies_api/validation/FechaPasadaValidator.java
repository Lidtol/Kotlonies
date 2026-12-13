package com.kotlonies_api.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Comprueba @FechaPasada.
 *
 * - ResolverStyle.STRICT hace que 2024-02-30 o 2023-02-29 fallen en lugar de
 *   "ajustarse" al último día del mes.
 * - "uuuu" (año sin era) es lo que exige el modo STRICT; con "yyyy" fallaría todo.
 * - La fecha de hoy se toma del ClockProvider de Bean Validation, igual que hace
 *   @PastOrPresent, para que se pueda fijar el reloj en los tests.
 */
public class FechaPasadaValidator implements ConstraintValidator<FechaPasada, String> {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        if (valor == null) {
            return true;
        }

        LocalDate fecha;
        try {
            fecha = LocalDate.parse(valor, FORMATO);
        } catch (DateTimeParseException e) {
            return false;
        }

        LocalDate hoy = LocalDate.now(context.getClockProvider().getClock());
        return !fecha.isAfter(hoy);
    }
}
