package com.habittracker.backend.repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.habittracker.backend.entity.HabitConfiguration;

public interface HabitConfigurationRepository
        extends JpaRepository<HabitConfiguration, Long> {
            @Query("""
    SELECT c
    FROM HabitConfiguration c
    WHERE c.habit.id = :habitId
      AND c.effectiveFrom <= :date
      AND (c.effectiveUntil IS NULL OR c.effectiveUntil > :date)
    ORDER BY c.effectiveFrom DESC
    """)
Optional<HabitConfiguration> findCurrentConfiguration(
        @Param("habitId") Long habitId,
        @Param("date") LocalDate date
);

Optional<HabitConfiguration>
findFirstByHabit_IdAndEffectiveUntilIsNullOrderByEffectiveFromDesc(
        Long habitId
);

boolean existsByHabit_IdAndEffectiveFromGreaterThanEqual(
        Long habitId,
        LocalDate date
);

List<HabitConfiguration> findAllByHabit_IdOrderByEffectiveFromAsc(
        Long habitId
);
}