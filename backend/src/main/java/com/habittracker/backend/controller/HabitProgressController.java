
package com.habittracker.backend.controller;

import com.habittracker.backend.dto.HabitProgressResponse;
import com.habittracker.backend.dto.RegisterHabitProgressRequest;
import com.habittracker.backend.service.HabitProgressService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/users/{userId}/habits/{habitId}/progress")
public class HabitProgressController {

    private final HabitProgressService progressService;

    public HabitProgressController(HabitProgressService progressService) {
        this.progressService = progressService;
    }

    // Registrar o actualizar el progreso de un día.
    @PutMapping
    public HabitProgressResponse registerProgress(
            @PathVariable Long userId,
            @PathVariable Long habitId,
            @Valid @RequestBody RegisterHabitProgressRequest request) {

        return progressService.registerProgress(
                userId, habitId, request);
    }

    // Consultar progreso dentro de un intervalo.
    @GetMapping
    public List<HabitProgressResponse> getProgress(
            @PathVariable Long userId,
            @PathVariable Long habitId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        return progressService.getProgress(
                userId, habitId, startDate, endDate);
    }
}
