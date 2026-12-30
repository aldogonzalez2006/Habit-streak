
package com.habittracker.backend.service;

import com.habittracker.backend.dto.HabitProgressResponse;
import com.habittracker.backend.dto.RegisterHabitProgressRequest;
import com.habittracker.backend.entity.Habit;
import com.habittracker.backend.entity.HabitConfiguration;
import com.habittracker.backend.entity.HabitProgress;
import com.habittracker.backend.enums.FrequencyType;
import com.habittracker.backend.enums.TrackingType;
import com.habittracker.backend.exception.ResourceNotFoundException;
import com.habittracker.backend.repository.HabitConfigurationRepository;
import com.habittracker.backend.repository.HabitProgressRepository;
import com.habittracker.backend.repository.HabitRepository;
import com.habittracker.backend.repository.HabitScheduleRepository;

import jakarta.transaction.Transactional;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class HabitProgressService {

    private static final ZoneId APP_ZONE =
            ZoneId.of("America/Mexico_City");

    private final HabitRepository habitRepository;
    private final HabitConfigurationRepository configurationRepository;
    private final HabitScheduleRepository scheduleRepository;
    private final HabitProgressRepository progressRepository;

    public HabitProgressService(
            HabitRepository habitRepository,
            HabitConfigurationRepository configurationRepository,
            HabitScheduleRepository scheduleRepository,
            HabitProgressRepository progressRepository) {

        this.habitRepository = habitRepository;
        this.configurationRepository = configurationRepository;
        this.scheduleRepository = scheduleRepository;
        this.progressRepository = progressRepository;
    }

    // CREATE OR UPDATE: registrar el progreso de un día.
    @Transactional
    public HabitProgressResponse registerProgress(
            Long userId,
            Long habitId,
            RegisterHabitProgressRequest request) {

        Habit habit = habitRepository
                .findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "El hábito no existe para este usuario."
                ));

        if (!habit.getIsActive()) {
            throw new IllegalArgumentException(
                    "No puedes registrar progreso en un hábito archivado."
            );
        }

        LocalDate progressDate = request.progressDate();

        validateDate(progressDate);

        HabitConfiguration configuration =
                configurationRepository.findCurrentConfiguration(
                        habitId,
                        progressDate
                ).orElseThrow(() -> new ResourceNotFoundException(
                        "No existe una configuración vigente para esa fecha."
                ));

        validateProgressValue(configuration, request.progressValue());

        validateScheduledDay(configuration, progressDate);

        HabitProgress progress = progressRepository
                .findByConfiguration_Habit_IdAndProgressDate(
                        habitId,
                        progressDate
                )
                .orElse(null);

        if (progress == null) {
            progress = new HabitProgress(
                    configuration,
                    progressDate,
                    request.progressValue()
            );
        } else {
            progress.updateProgress(request.progressValue());
        }

        progress = progressRepository.save(progress);

        return toResponse(progress);
    }

    // READ: consultar el progreso dentro de un intervalo.
    @Transactional
    public List<HabitProgressResponse> getProgress(
            Long userId,
            Long habitId,
            LocalDate startDate,
            LocalDate endDate) {

        findHabit(userId, habitId);

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Las fechas de inicio y fin son obligatorias."
            );
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "La fecha final no puede ser anterior a la inicial."
            );
        }

        return progressRepository
                .findAllByConfiguration_Habit_IdAndProgressDateBetweenOrderByProgressDateAsc(
                        habitId,
                        startDate,
                        endDate
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // VALIDATION: fecha del registro.
    private void validateDate(LocalDate date) {

        if (date == null) {
            throw new IllegalArgumentException(
                    "La fecha del progreso es obligatoria."
            );
        }

        if (date.isAfter(LocalDate.now(APP_ZONE))) {
            throw new IllegalArgumentException(
                    "No puedes registrar progreso en una fecha futura."
            );
        }
    }

    // VALIDATION: valor según el tipo de seguimiento.
    private void validateProgressValue(
            HabitConfiguration configuration,
            BigDecimal value) {

        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "El progreso debe ser un valor no negativo."
            );
        }

        if (configuration.getTrackingType() == TrackingType.BOOLEAN) {

            if (value.compareTo(BigDecimal.ZERO) != 0
                    && value.compareTo(BigDecimal.ONE) != 0) {

                throw new IllegalArgumentException(
                        "Los hábitos BOOLEAN solo aceptan valores 0 o 1."
                );
            }
        }
    }

    // VALIDATION: día permitido por la configuración.
    private void validateScheduledDay(
            HabitConfiguration configuration,
            LocalDate date) {

        if (configuration.getFrequencyType()
                != FrequencyType.SPECIFIC_DAYS) {
            return;
        }

        short dayOfWeek = (short) date.getDayOfWeek().getValue();

        boolean allowedDay = scheduleRepository
                .findAllByConfiguration_Id(configuration.getId())
                .stream()
                .anyMatch(schedule ->
                        schedule.getId().getDayOfWeek() == dayOfWeek
                );

        if (!allowedDay) {
            throw new IllegalArgumentException(
                    "Este hábito no está programado para ese día."
            );
        }
    }

    // REPOSITORY HELPER.
    private Habit findHabit(Long userId, Long habitId) {

        return habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "El hábito no existe para este usuario."
                ));
    }

    // DTO MAPPING.
    private HabitProgressResponse toResponse(HabitProgress progress) {

        HabitConfiguration configuration = progress.getConfiguration();

        boolean completed;

        if (configuration.getTrackingType() == TrackingType.BOOLEAN) {
            completed = progress.getProgressValue()
                    .compareTo(BigDecimal.ONE) == 0;
        } else {
            completed = progress.getProgressValue()
                    .compareTo(configuration.getTargetValue()) >= 0;
        }

        return new HabitProgressResponse(
                progress.getId(),
                configuration.getHabit().getId(),
                configuration.getId(),
                progress.getProgressDate(),
                progress.getProgressValue(),
                completed,
                progress.getCreatedAt(),
                progress.getUpdatedAt()
        );
    }
}
