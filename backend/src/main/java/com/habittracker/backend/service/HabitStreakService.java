package com.habittracker.backend.service;

import com.habittracker.backend.dto.HabitStreakResponse;
import com.habittracker.backend.entity.Habit;
import com.habittracker.backend.entity.HabitConfiguration;
import com.habittracker.backend.entity.HabitProgress;
import com.habittracker.backend.entity.HabitSchedule;
import com.habittracker.backend.enums.FrequencyType;
import com.habittracker.backend.enums.TrackingType;
import com.habittracker.backend.exception.ResourceNotFoundException;
import com.habittracker.backend.repository.HabitConfigurationRepository;
import com.habittracker.backend.repository.HabitProgressRepository;
import com.habittracker.backend.repository.HabitRepository;
import com.habittracker.backend.repository.HabitScheduleRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class HabitStreakService {

    private final HabitRepository habitRepository;
    private final HabitConfigurationRepository configurationRepository;
    private final HabitScheduleRepository scheduleRepository;
    private final HabitProgressRepository progressRepository;
    private final ZoneId zoneId;

    public HabitStreakService(
            HabitRepository habitRepository,
            HabitConfigurationRepository configurationRepository,
            HabitScheduleRepository scheduleRepository,
            HabitProgressRepository progressRepository,
            @Value("${app.time-zone:America/Mexico_City}") String timeZone
    ) {
        this.habitRepository = habitRepository;
        this.configurationRepository = configurationRepository;
        this.scheduleRepository = scheduleRepository;
        this.progressRepository = progressRepository;
        this.zoneId = ZoneId.of(timeZone);
    }

    public HabitStreakResponse getStreak(Long userId, Long habitId) {

        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "El hábito no existe para este usuario."
                        )
                );

        LocalDate today = LocalDate.now(zoneId);

        List<HabitConfiguration> configurations =
                configurationRepository.findAllByHabit_IdOrderByEffectiveFromAsc(
                        habit.getId()
                );

        if (configurations.isEmpty()) {
            return new HabitStreakResponse(
                    habitId, 0, 0, 0, null, null
            );
        }

        LocalDate firstDate = configurations.get(0).getEffectiveFrom();

        List<HabitProgress> progressRecords =
                progressRepository
                        .findAllByConfiguration_Habit_IdAndProgressDateBetweenOrderByProgressDateAsc(
                                habitId, firstDate, today
                        );

        Map<LocalDate, HabitProgress> progressByDate = new HashMap<>();

        for (HabitProgress progress : progressRecords) {
            progressByDate.put(
                    progress.getProgressDate(),
                    progress
            );
        }

        List<PeriodResult> periods = new ArrayList<>();

        for (int i = 0; i < configurations.size(); i++) {

            HabitConfiguration configuration = configurations.get(i);

            LocalDate segmentStart = configuration.getEffectiveFrom();

            LocalDate segmentEnd = configuration.getEffectiveUntil() == null
                    ? today
                    : configuration.getEffectiveUntil().minusDays(1);

            if (segmentStart.isAfter(today)) {
                continue;
            }

            if (segmentEnd.isAfter(today)) {
                segmentEnd = today;
            }

            // Una configuración que comienza después de un intervalo
            // sin configuración debe iniciar una nueva racha.
            if (i > 0) {
                HabitConfiguration previous = configurations.get(i - 1);

                LocalDate previousEnd = previous.getEffectiveUntil();

                if (previousEnd != null
                        && previousEnd.isBefore(segmentStart)) {

                    periods.add(PeriodResult.failed(
                            previousEnd,
                            segmentStart.minusDays(1)
                    ));
                }
            }

            if (segmentEnd.isBefore(segmentStart)) {
                continue;
            }

            switch (configuration.getFrequencyType()) {

                case DAILY -> evaluateDailyPeriod(
                        configuration,
                        segmentStart,
                        segmentEnd,
                        today,
                        progressByDate,
                        periods
                );

                case SPECIFIC_DAYS -> evaluateSpecificDaysPeriod(
                        configuration,
                        segmentStart,
                        segmentEnd,
                        today,
                        progressByDate,
                        periods
                );

                case WEEKLY_TARGET -> evaluateWeeklyPeriod(
                        configuration,
                        segmentStart,
                        segmentEnd,
                        today,
                        progressByDate,
                        periods
                );
            }
        }

        periods.sort(
                Comparator.comparing(PeriodResult::startDate)
                        .thenComparing(PeriodResult::endDate)
        );

        int longestStreak = calculateLongestStreak(periods);
        int currentStreak = calculateCurrentStreak(periods);
        int totalCompleted = calculateTotalCompleted(periods);

        HabitConfiguration currentConfiguration =
                configurationRepository.findCurrentConfiguration(
                        habitId, today
                ).orElseGet(() ->
                        configurations.get(configurations.size() - 1)
                );

       LocalDate lastCompletedDate = periods.stream()
        .filter(PeriodResult::completed)
        .filter(period -> !period.provisional())
        .map(PeriodResult::lastCompletedDate)
        .filter(date -> date != null)
        .max(LocalDate::compareTo)
        .orElse(null);

        return new HabitStreakResponse(
                habitId,
                currentStreak,
                longestStreak,
                totalCompleted,
                currentConfiguration.getFrequencyType().name(),
                lastCompletedDate
        );
    }

    private void evaluateDailyPeriod(
            HabitConfiguration configuration,
            LocalDate start,
            LocalDate end,
            LocalDate today,
            Map<LocalDate, HabitProgress> progressByDate,
            List<PeriodResult> periods
    ) {

        LocalDate date = start;

        while (!date.isAfter(end)) {

            boolean completed = isDateCompleted(
                    configuration,
                    date,
                    progressByDate
            );

            boolean provisional = date.equals(today)
        && (configuration.getEffectiveUntil() == null
        || configuration.getEffectiveUntil().isAfter(today));

            periods.add(new PeriodResult(
                    date,
                    date,
                    completed,
                    provisional && !completed,
                    completed ? date : null
            ));

            date = date.plusDays(1);
        }
    }

    private void evaluateSpecificDaysPeriod(
            HabitConfiguration configuration,
            LocalDate start,
            LocalDate end,
            LocalDate today,
            Map<LocalDate, HabitProgress> progressByDate,
            List<PeriodResult> periods
    ) {

        Set<Short> scheduledDays = scheduleRepository
                .findAllByConfiguration_Id(configuration.getId())
                .stream()
                .map(schedule -> schedule.getId().getDayOfWeek())
                .collect(Collectors.toSet());

        LocalDate date = start;

        while (!date.isAfter(end)) {

            short dayNumber = (short) date.getDayOfWeek().getValue();

            if (scheduledDays.contains(dayNumber)) {

                boolean completed = isDateCompleted(
                        configuration,
                        date,
                        progressByDate
                );
                
                boolean provisional = date.equals(today)
        && (configuration.getEffectiveUntil() == null
        || configuration.getEffectiveUntil().isAfter(today));

                periods.add(new PeriodResult(
                        date,
                        date,
                        completed,
                        provisional && !completed,
                        completed ? date : null
                ));
            }

            date = date.plusDays(1);
        }
    }

    private void evaluateWeeklyPeriod(
            HabitConfiguration configuration,
            LocalDate start,
            LocalDate end,
            LocalDate today,
            Map<LocalDate, HabitProgress> progressByDate,
            List<PeriodResult> periods
    ) {

        LocalDate weekStart = start.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
        );

        while (!weekStart.isAfter(end)) {

            LocalDate weekEnd = weekStart.plusDays(6);

            LocalDate activeStart = start.isAfter(weekStart)
                    ? start
                    : weekStart;

            LocalDate activeEnd = end.isBefore(weekEnd)
                    ? end
                    : weekEnd;

            int activeDays = (int) (
                    activeEnd.toEpochDay() - activeStart.toEpochDay() + 1
            );

            int requiredCompletions = BigDecimal
                    .valueOf(configuration.getWeeklyTargetCount())
                    .multiply(BigDecimal.valueOf(activeDays))
                    .divide(BigDecimal.valueOf(7), 0, RoundingMode.CEILING)
                    .intValue();

            int completedDays = 0;
            LocalDate lastCompletedDate = null;

            LocalDate date = activeStart;

            while (!date.isAfter(activeEnd)) {

                if (isDateCompleted(configuration, date, progressByDate)) {
                    completedDays++;
                    lastCompletedDate = date;
                }

                date = date.plusDays(1);
            }

            boolean completed = completedDays >= requiredCompletions;

           boolean provisional = !weekEnd.isBefore(today)
        && (configuration.getEffectiveUntil() == null
        || configuration.getEffectiveUntil().isAfter(today));

            periods.add(new PeriodResult(
                    activeStart,
                    activeEnd,
                    completed,
                    provisional && !completed,
                    completed ? lastCompletedDate : null
            ));

            weekStart = weekStart.plusWeeks(1);
        }
    }

    private boolean isDateCompleted(
            HabitConfiguration configuration,
            LocalDate date,
            Map<LocalDate, HabitProgress> progressByDate
    ) {

        HabitProgress progress = progressByDate.get(date);

        if (progress == null) {
            return false;
        }

        BigDecimal value = progress.getProgressValue();

        if (configuration.getTrackingType() == TrackingType.BOOLEAN) {
            return value.compareTo(BigDecimal.ONE) == 0;
        }

        return value.compareTo(configuration.getTargetValue()) >= 0;
    }

    private int calculateLongestStreak(List<PeriodResult> periods) {

    int current = 0;
    int longest = 0;

    for (PeriodResult period : periods) {

        if (period.completed() && !period.provisional()) {
            current++;
            longest = Math.max(longest, current);
        } else if (!period.provisional()) {
            current = 0;
        }
    }

    return longest;
}

    private int calculateCurrentStreak(List<PeriodResult> periods) {

        int streak = 0;

        for (int i = periods.size() - 1; i >= 0; i--) {

            PeriodResult period = periods.get(i);

            if (period.completed() || period.provisional()) {
                streak++;
            } else {
                break;
            }
        }

        return streak;
    }

   private int calculateTotalCompleted(List<PeriodResult> periods) {

    return (int) periods.stream()
            .filter(PeriodResult::completed)
            .filter(period -> !period.provisional())
            .count();
}

    private record PeriodResult(
            LocalDate startDate,
            LocalDate endDate,
            boolean completed,
            boolean provisional,
            LocalDate lastCompletedDate
    ) {

        private static PeriodResult failed(
                LocalDate startDate,
                LocalDate endDate
        ) {
            return new PeriodResult(
                    startDate,
                    endDate,
                    false,
                    false,
                    null
            );
        }
    }
}