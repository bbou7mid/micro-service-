package com.peerlearn.analytics.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "indicators",
        uniqueConstraints = @UniqueConstraint(columnNames = {"type", "ref_id"}))
public class Indicator {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    @Enumerated(EnumType.STRING)
    private IndicatorType type;

    @Column(name = "indicator_value", nullable = false)
    private double value;

    @Column(nullable = false)
    private LocalDateTime computedAt;

    @Column(name = "ref_id")
    private Long refId;

    public Indicator() {}

    public Indicator(IndicatorType type, double value, LocalDateTime computedAt, Long refId) {
        this.type = type;
        this.value = value;
        this.computedAt = computedAt;
        this.refId = refId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public IndicatorType getType() { return type; }
    public void setType(IndicatorType type) { this.type = type; }
    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }
    public LocalDateTime getComputedAt() { return computedAt; }
    public void setComputedAt(LocalDateTime computedAt) { this.computedAt = computedAt; }
    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }
}
