
package com.habittracker.backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Objects;

@Entity
@Table(name = "habit_progress")
public class HabitProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(
            name = "configuration_id",
            referencedColumnName = "id",
            nullable = false
        ),
        @JoinColumn(
            name = "habit_id",
            referencedColumnName = "habit_id",
            nullable = false
        )
    })
    private HabitConfiguration configuration;

    @Column(name = "progress_date", nullable = false)
    private LocalDate progressDate;

    @Column(
        name = "progress_value",
        nullable = false,
        precision = 10,
        scale = 2
    )
    private BigDecimal progressValue;

    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private OffsetDateTime createdAt;

    @Column(
        name = "updated_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private OffsetDateTime updatedAt;

    protected HabitProgress() {
        // Constructor requerido por JPA
    }

    public HabitProgress(
            HabitConfiguration configuration,
            LocalDate progressDate,
            BigDecimal progressValue) {

        this.configuration = Objects.requireNonNull(configuration);
        this.progressDate = Objects.requireNonNull(progressDate);
        this.progressValue = Objects.requireNonNull(progressValue);

        if (progressValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "El progreso no puede ser negativo."
            );
        }
    }

    public Long getId() {
        return id;
    }

    public HabitConfiguration getConfiguration() {
        return configuration;
    }

    public LocalDate getProgressDate() {
        return progressDate;
    }

    public BigDecimal getProgressValue() {
        return progressValue;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void updateProgress(BigDecimal progressValue) {
        Objects.requireNonNull(progressValue);

        if (progressValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "El progreso no puede ser negativo."
            );
        }

        this.progressValue = progressValue;
    }
}
