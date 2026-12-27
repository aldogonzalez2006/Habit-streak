package com.habittracker.backend.repository;

import com.habittracker.backend.entity.HabitSchedule;
import com.habittracker.backend.entity.HabitScheduleId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HabitScheduleRepository
        extends JpaRepository<HabitSchedule, HabitScheduleId> {

    List<HabitSchedule> findAllByConfiguration_Id(Long configurationId);
}