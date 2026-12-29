
package com.habittracker.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RegisterHabitProgressRequest(

        @NotNull(message = "La fecha del progreso es obligatoria.")
        LocalDate progressDate,

        @NotNull(message = "El valor del progreso es obligatorio.")
        @DecimalMin(
            value = "0.00",
            message = "El progreso no puede ser negativo."
        )
        @Digits(
            integer = 8,
            fraction = 2,
            message = "El progreso admite hasta 8 enteros y 2 decimales."
        )
        BigDecimal progressValue

) {}
