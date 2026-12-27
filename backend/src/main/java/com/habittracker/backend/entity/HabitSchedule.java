package com.habittracker.backend.entity;

import jakarta.persistence.*;

import java.util.Objects;

@Entity
@Table(name = "habit_schedules")
public class HabitSchedule {

    @EmbeddedId
    private HabitScheduleId id;

    @MapsId("configurationId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "configuration_id", nullable = false)
    private HabitConfiguration configuration;

    protected HabitSchedule() {
        // Constructor requerido por JPA
    }

    public HabitSchedule(HabitConfiguration configuration, short dayOfWeek) {

        this.configuration = Objects.requireNonNull(configuration);

        if (dayOfWeek < 1 || dayOfWeek > 7) {
            throw new IllegalArgumentException(
                    "El día debe estar entre 1 y 7."
            );
        }

        this.id = new HabitScheduleId(
                configuration.getId(),
                dayOfWeek
        );
    }

    public HabitScheduleId getId() {
        return id;
    }

    public HabitConfiguration getConfiguration() {
        return configuration;
    }
}