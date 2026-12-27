
package com.habittracker.backend.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.habittracker.backend.dto.CreateHabitConfigurationRequest;
import com.habittracker.backend.dto.HabitConfigurationResponse;
import com.habittracker.backend.service.HabitConfigurationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users/{userId}/habits/{habitId}/configurations")
public class HabitConfigurationController {

    private final HabitConfigurationService configurationService;

    public HabitConfigurationController(
            HabitConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HabitConfigurationResponse createConfiguration(
            @PathVariable Long userId,
            @PathVariable Long habitId,
            @Valid @RequestBody CreateHabitConfigurationRequest request) {

        return configurationService.createConfiguration(
                userId, habitId, request);
    }

    @GetMapping("/current")
    public HabitConfigurationResponse getCurrentConfiguration(
            @PathVariable Long userId,
            @PathVariable Long habitId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        return configurationService.getCurrentConfiguration(
                userId, habitId, date);
    }

    @PutMapping
    public HabitConfigurationResponse updateConfiguration(
            @PathVariable Long userId,
            @PathVariable Long habitId,
            @Valid @RequestBody CreateHabitConfigurationRequest request) {

        return configurationService.updateConfiguration(
                userId, habitId, request);
    }
}
