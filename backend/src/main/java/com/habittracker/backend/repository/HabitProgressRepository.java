
package com.habittracker.backend.repository;

import com.habittracker.backend.entity.HabitProgress;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HabitProgressRepository
        extends JpaRepository<HabitProgress, Long> {

    Optional<HabitProgress>
    findByConfiguration_Habit_IdAndProgressDate(
            Long habitId,
            LocalDate progressDate
    );

    List<HabitProgress>
    findAllByConfiguration_Habit_IdAndProgressDateBetweenOrderByProgressDateAsc(
            Long habitId,
            LocalDate startDate,
            LocalDate endDate
    );
}
