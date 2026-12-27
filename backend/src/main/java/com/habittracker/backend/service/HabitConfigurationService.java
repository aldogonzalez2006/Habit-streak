
package com.habittracker.backend.service;

import com.habittracker.backend.dto.CreateHabitConfigurationRequest;
import com.habittracker.backend.dto.HabitConfigurationResponse;
import com.habittracker.backend.entity.Habit;
import com.habittracker.backend.entity.HabitConfiguration;
import com.habittracker.backend.entity.HabitSchedule;
import com.habittracker.backend.enums.FrequencyType;
import com.habittracker.backend.enums.TrackingType;
import com.habittracker.backend.exception.ResourceNotFoundException;
import com.habittracker.backend.repository.HabitConfigurationRepository;
import com.habittracker.backend.repository.HabitRepository;
import com.habittracker.backend.repository.HabitScheduleRepository;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class HabitConfigurationService {

    private static final ZoneId APP_ZONE =
            ZoneId.of("America/Mexico_City");

    private final HabitRepository habitRepository;
    private final HabitConfigurationRepository configurationRepository;
    private final HabitScheduleRepository scheduleRepository;
    private final EntityManager entityManager;

    public HabitConfigurationService(
            HabitRepository habitRepository,
            HabitConfigurationRepository configurationRepository,
            HabitScheduleRepository scheduleRepository,
            EntityManager entityManager) {

        this.habitRepository = habitRepository;
        this.configurationRepository = configurationRepository;
        this.scheduleRepository = scheduleRepository;
        this.entityManager = entityManager;
    }

    // CREATE: crear la configuración inicial de un hábito.
    @Transactional
    public HabitConfigurationResponse createConfiguration(
            Long userId,
            Long habitId,
            CreateHabitConfigurationRequest request) {

        validateConfiguration(request);
        validateNotPast(request.effectiveFrom());

        Habit habit = findActiveHabit(userId, habitId);

        HabitConfiguration configuration = new HabitConfiguration(
                habit,
                request.trackingType(),
                request.frequencyType(),
                request.targetValue(),
                normalizeUnit(request.unit()),
                request.weeklyTargetCount(),
                request.effectiveFrom(),
                null
        );

        configurationRepository.saveAndFlush(configuration);

        List<Short> days = normalizeDays(request.daysOfWeek());

        saveSchedules(configuration, days);

        entityManager.refresh(configuration);

        return toResponse(configuration, days);
    }

    // READ: consultar la configuración vigente en una fecha.
    @Transactional
    public HabitConfigurationResponse getCurrentConfiguration(
            Long userId,
            Long habitId,
            LocalDate date) {

        findHabit(userId, habitId);

        HabitConfiguration configuration =
                configurationRepository.findCurrentConfiguration(
                        habitId,
                        date
                ).orElseThrow(() -> new ResourceNotFoundException(
                        "No existe una configuración vigente para esa fecha."
                ));

        List<Short> days = scheduleRepository
                .findAllByConfiguration_Id(configuration.getId())
                .stream()
                .map(schedule -> schedule.getId().getDayOfWeek())
                .sorted()
                .toList();

        return toResponse(configuration, days);
    }

    // UPDATE: crear una nueva versión y conservar la anterior.
    @Transactional
    public HabitConfigurationResponse updateConfiguration(
            Long userId,
            Long habitId,
            CreateHabitConfigurationRequest request) {

        validateConfiguration(request);
        validateFutureDate(request.effectiveFrom());

        Habit habit = findActiveHabit(userId, habitId);

        boolean futureConfigurationExists =
                configurationRepository
                        .existsByHabit_IdAndEffectiveFromGreaterThanEqual(
                                habitId,
                                request.effectiveFrom()
                        );

        if (futureConfigurationExists) {
            throw new IllegalArgumentException(
                    "Ya existe una configuración programada para esa fecha o después."
            );
        }

        HabitConfiguration previousConfiguration =
                configurationRepository.findCurrentConfiguration(
                        habitId,
                        request.effectiveFrom().minusDays(1)
                ).orElseThrow(() -> new IllegalArgumentException(
                        "No existe una configuración vigente antes de la nueva fecha."
                ));

                // El límite final es exclusivo.
                previousConfiguration.closeAt(request.effectiveFrom());

                // Persistir el cierre antes de insertar la nueva configuración.
                configurationRepository.saveAndFlush(previousConfiguration);

                HabitConfiguration newConfiguration = new HabitConfiguration(
                habit,
                request.trackingType(),
                request.frequencyType(),
                request.targetValue(),
                normalizeUnit(request.unit()),
                request.weeklyTargetCount(),
                request.effectiveFrom(),
                null
        );

        configurationRepository.saveAndFlush(newConfiguration);

        List<Short> days = normalizeDays(request.daysOfWeek());

        saveSchedules(newConfiguration, days);

        entityManager.refresh(newConfiguration);

        return toResponse(newConfiguration, days);
    }

    // VALIDATION: reglas de seguimiento y frecuencia.
    private void validateConfiguration(
            CreateHabitConfigurationRequest request) {

        if (request.trackingType() == null
                || request.frequencyType() == null) {
            throw new IllegalArgumentException(
                    "El tipo de seguimiento y la frecuencia son obligatorios."
            );
        }

        if (request.trackingType() == TrackingType.BOOLEAN) {

            if (request.targetValue() != null || request.unit() != null) {
                throw new IllegalArgumentException(
                        "Los hábitos BOOLEAN no deben tener meta ni unidad."
                );
            }

        } else if (request.trackingType() == TrackingType.QUANTITY) {

            BigDecimal target = request.targetValue();

            if (target == null || target.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Los hábitos QUANTITY requieren una meta mayor que cero."
                );
            }

            if (request.unit() == null || request.unit().isBlank()) {
                throw new IllegalArgumentException(
                        "Los hábitos QUANTITY requieren una unidad."
                );
            }
        }

        if (request.frequencyType() == FrequencyType.WEEKLY_TARGET) {

            Short weeklyTarget = request.weeklyTargetCount();

            if (weeklyTarget == null || weeklyTarget < 1 || weeklyTarget > 7) {
                throw new IllegalArgumentException(
                        "El objetivo semanal debe estar entre 1 y 7."
                );
            }

            if (request.daysOfWeek() != null
                    && !request.daysOfWeek().isEmpty()) {
                throw new IllegalArgumentException(
                        "WEEKLY_TARGET no debe especificar días concretos."
                );
            }

        } else {

            if (request.weeklyTargetCount() != null) {
                throw new IllegalArgumentException(
                        "Esta frecuencia no debe especificar un objetivo semanal."
                );
            }

            if (request.frequencyType() == FrequencyType.SPECIFIC_DAYS) {
                validateDaysOfWeek(request.daysOfWeek());

            } else if (request.daysOfWeek() != null
                    && !request.daysOfWeek().isEmpty()) {
                throw new IllegalArgumentException(
                        "DAILY no debe especificar días concretos."
                );
            }
        }
    }

    private void validateDaysOfWeek(List<Short> daysOfWeek) {

        if (daysOfWeek == null || daysOfWeek.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes especificar al menos un día."
            );
        }

        Set<Short> uniqueDays = new HashSet<>();

        for (Short day : daysOfWeek) {

            if (day == null || day < 1 || day > 7) {
                throw new IllegalArgumentException(
                        "Los días deben estar entre 1 y 7."
                );
            }

            if (!uniqueDays.add(day)) {
                throw new IllegalArgumentException(
                        "No puedes repetir días de la semana."
                );
            }
        }
    }

    // DATE VALIDATION.
    private void validateNotPast(LocalDate date) {

        LocalDate today = LocalDate.now(APP_ZONE);

        if (date.isBefore(today)) {
            throw new IllegalArgumentException(
                    "La configuración no puede comenzar en una fecha pasada."
            );
        }
    }

    private void validateFutureDate(LocalDate date) {

        LocalDate today = LocalDate.now(APP_ZONE);

        if (!date.isAfter(today)) {
            throw new IllegalArgumentException(
                    "La nueva configuración debe comenzar en una fecha futura."
            );
        }
    }

    // REPOSITORY HELPERS.
    private Habit findHabit(Long userId, Long habitId) {

        return habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "El hábito no existe para este usuario."
                ));
    }

    private Habit findActiveHabit(Long userId, Long habitId) {

        Habit habit = findHabit(userId, habitId);

        if (!habit.getIsActive()) {
            throw new IllegalArgumentException(
                    "No puedes configurar un hábito archivado."
            );
        }

        return habit;
    }

    // SCHEDULE HELPERS.
    private List<Short> normalizeDays(List<Short> days) {

        if (days == null) {
            return List.of();
        }

        return days.stream()
                .sorted()
                .toList();
    }

    private void saveSchedules(
            HabitConfiguration configuration,
            List<Short> days) {

        if (days.isEmpty()) {
            return;
        }

        List<HabitSchedule> schedules = new ArrayList<>();

        for (Short day : days) {
            schedules.add(new HabitSchedule(configuration, day));
        }

        scheduleRepository.saveAll(schedules);
    }

    // DTO MAPPING.
    private HabitConfigurationResponse toResponse(
            HabitConfiguration configuration,
            List<Short> days) {

        return new HabitConfigurationResponse(
                configuration.getId(),
                configuration.getHabit().getId(),
                configuration.getTrackingType(),
                configuration.getFrequencyType(),
                configuration.getTargetValue(),
                configuration.getUnit(),
                configuration.getWeeklyTargetCount(),
                configuration.getEffectiveFrom(),
                configuration.getEffectiveUntil(),
                configuration.getCreatedAt(),
                days.stream()
                        .sorted(Comparator.naturalOrder())
                        .toList()
        );
    }

    private String normalizeUnit(String unit) {

        return unit == null ? null : unit.trim();
    }
}
