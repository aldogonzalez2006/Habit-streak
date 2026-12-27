package com.habittracker.backend.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class HabitScheduleId implements Serializable {

    @Column(name = "configuration_id")
    private Long configurationId;

    @Column(name = "day_of_week")
    private Short dayOfWeek;

    protected HabitScheduleId() {
        // Constructor requerido por JPA
    }

    public HabitScheduleId(Long configurationId, Short dayOfWeek) {
        this.configurationId = configurationId;
        this.dayOfWeek = dayOfWeek;
    }

    public Long getConfigurationId() {
        return configurationId;
    }

    public Short getDayOfWeek() {
        return dayOfWeek;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof HabitScheduleId that)) return false;

        return Objects.equals(configurationId, that.configurationId)
                && Objects.equals(dayOfWeek, that.dayOfWeek);
    }

    @Override
    public int hashCode() {
        return Objects.hash(configurationId, dayOfWeek);
    }
}
