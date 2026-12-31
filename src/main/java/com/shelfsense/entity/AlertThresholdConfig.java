package com.shelfsense.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "alert_threshold_config")
public class AlertThresholdConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public int criticalDays;
    public int warningDays;
    public int upcomingDays;
    public boolean allowBestBeforeSaleWithWarning;
    public Instant updatedAt;

    protected AlertThresholdConfig() {}

    public AlertThresholdConfig(
            int criticalDays,
            int warningDays,
            int upcomingDays,
            boolean allowBestBeforeSaleWithWarning,
            Instant updatedAt) {
        this.criticalDays = criticalDays;
        this.warningDays = warningDays;
        this.upcomingDays = upcomingDays;
        this.allowBestBeforeSaleWithWarning = allowBestBeforeSaleWithWarning;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public int getCriticalDays() {
        return criticalDays;
    }

    public int getWarningDays() {
        return warningDays;
    }

    public int getUpcomingDays() {
        return upcomingDays;
    }

    public boolean getAllowBestBeforeSaleWithWarning() {
        return allowBestBeforeSaleWithWarning;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
