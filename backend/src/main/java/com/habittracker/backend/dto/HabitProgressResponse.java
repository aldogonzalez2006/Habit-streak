
package com.habittracker.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record HabitProgressResponse(

        Long id,
        Long habitId,
        Long configurationId,
        LocalDate progressDate,
        BigDecimal progressValue,
        boolean completed,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt

) {}
