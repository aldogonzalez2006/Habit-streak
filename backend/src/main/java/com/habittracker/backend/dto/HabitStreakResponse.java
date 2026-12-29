package com.habittracker.backend.dto;

import java.time.LocalDate;

public record HabitStreakResponse(
        Long habitId,
        int currentStreak,
        int longestStreak,
        int totalCompleted,
        String periodType,
        LocalDate lastCompletedDate
) {
}