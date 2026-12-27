
package com.habittracker.backend.entity;

import com.habittracker.backend.enums.TrackingType;
import com.habittracker.backend.enums.FrequencyType;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "habit_configurations")
public class HabitConfiguration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "habit_id", nullable = false)
    private Habit habit;

    @Enumerated(EnumType.STRING)
    @Column(name = "tracking_type", nullable = false, length = 20)
    private TrackingType trackingType;

    @Enumerated(EnumType.STRING)
    @Column(name = "frequency_type", nullable = false, length = 20)
    private FrequencyType frequencyType;

    @Column(name = "target_value", precision = 10, scale = 2)
    private BigDecimal targetValue;

    @Column(name = "unit", length = 30)
    private String unit;

    @Column(name = "weekly_target_count")
    private Short weeklyTargetCount;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_until")
    private LocalDate effectiveUntil;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected HabitConfiguration() {
        // Constructor requerido por JPA
    }

    public HabitConfiguration(
            Habit habit,
            TrackingType trackingType,
            FrequencyType frequencyType,
            BigDecimal targetValue,
            String unit,
            Short weeklyTargetCount,
            LocalDate effectiveFrom,
            LocalDate effectiveUntil) {

        this.habit = habit;
        this.trackingType = trackingType;
        this.frequencyType = frequencyType;
        this.targetValue = targetValue;
        this.unit = unit;
        this.weeklyTargetCount = weeklyTargetCount;
        this.effectiveFrom = effectiveFrom;
        this.effectiveUntil = effectiveUntil;
    }

    public Long getId() { return id; }
    public Habit getHabit() { return habit; }
    public TrackingType getTrackingType() { return trackingType; }
    public FrequencyType getFrequencyType() { return frequencyType; }
    public BigDecimal getTargetValue() { return targetValue; }
    public String getUnit() { return unit; }
    public Short getWeeklyTargetCount() { return weeklyTargetCount; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public LocalDate getEffectiveUntil() { return effectiveUntil; }
    public OffsetDateTime getCreatedAt() { return createdAt; }

  public void closeAt(LocalDate effectiveUntil) {
    if (effectiveUntil == null || !effectiveUntil.isAfter(effectiveFrom)) {
        throw new IllegalArgumentException(
                "La fecha de finalización debe ser posterior al inicio."
        );
    }

    this.effectiveUntil = effectiveUntil;
}

}
