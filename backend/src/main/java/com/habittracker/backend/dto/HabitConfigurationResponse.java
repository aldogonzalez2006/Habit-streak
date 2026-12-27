
package com.habittracker.backend.dto;

import com.habittracker.backend.enums.TrackingType;
import com.habittracker.backend.enums.FrequencyType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record HabitConfigurationResponse(

        Long id,
        Long habitId,
        TrackingType trackingType,
        FrequencyType frequencyType,
        BigDecimal targetValue,
        String unit,
        Short weeklyTargetCount,
        LocalDate effectiveFrom,
        LocalDate effectiveUntil,
        OffsetDateTime createdAt,
        List<Short> daysOfWeek

) {}
