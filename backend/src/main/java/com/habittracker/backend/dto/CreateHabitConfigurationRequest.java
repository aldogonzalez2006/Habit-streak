package com.habittracker.backend.dto;

import com.habittracker.backend.enums.TrackingType;
import com.habittracker.backend.enums.FrequencyType;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CreateHabitConfigurationRequest(

        @NotNull(message = "El tipo de seguimiento es obligatorio.")
        TrackingType trackingType,

        @NotNull(message = "La frecuencia es obligatoria.")
        FrequencyType frequencyType,

        @DecimalMin(value = "0.01", message = "La meta debe ser mayor que cero.")
        @Digits(integer = 8, fraction = 2,
                message = "La meta admite hasta 8 enteros y 2 decimales.")
        BigDecimal targetValue,

        @Size(max = 30, message = "La unidad no puede superar 30 caracteres.")
        String unit,

        @Min(value = 1, message = "El objetivo semanal mínimo es 1.")
        @Max(value = 7, message = "El objetivo semanal máximo es 7.")
        Short weeklyTargetCount,

        @NotNull(message = "La fecha de inicio es obligatoria.")
        LocalDate effectiveFrom,

        @Size(max = 7, message = "No puedes indicar más de 7 días.")
        List<@NotNull @Min(1) @Max(7) Short> daysOfWeek

) {}