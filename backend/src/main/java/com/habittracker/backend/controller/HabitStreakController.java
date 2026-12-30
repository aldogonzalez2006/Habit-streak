package com.habittracker.backend.controller;

import com.habittracker.backend.dto.HabitStreakResponse;
import com.habittracker.backend.service.HabitStreakService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/{userId}/habits/{habitId}/streak")
public class HabitStreakController {

    private final HabitStreakService habitStreakService;

    public HabitStreakController(HabitStreakService habitStreakService) {
        this.habitStreakService = habitStreakService;
    }

    @GetMapping
    public HabitStreakResponse getStreak(
            @PathVariable Long userId,
            @PathVariable Long habitId
    ) {
        return habitStreakService.getStreak(userId, habitId);
    }
}