package com.lab.reservations;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservations")
public class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long resourceId;
    private Long userId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    @Column(columnDefinition = "text")
    private String purpose;
    @Enumerated(EnumType.STRING)
    private ReservationStatus status;
    @Column(columnDefinition = "text")
    private String rejectionReason;
    private Long decidedBy;
    private LocalDateTime decidedAt;
    @Column(insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Reservation() {}

    /** A new request always starts as PENDING_APPROVAL. */
    Reservation(Long resourceId, Long userId, LocalDateTime startTime, LocalDateTime endTime, String purpose) {
        this.resourceId = resourceId;
        this.userId = userId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.purpose = purpose;
        this.status = ReservationStatus.PENDING_APPROVAL;
    }

    void approve(Long adminId, LocalDateTime now) {
        changeStatus(ReservationStatus.APPROVED);
        decidedBy = adminId;
        decidedAt = now;
    }

    void reject(Long adminId, String reason, LocalDateTime now) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A rejection reason is required");
        }
        changeStatus(ReservationStatus.REJECTED);
        rejectionReason = reason;
        decidedBy = adminId;
        decidedAt = now;
    }

    void cancel() {
        changeStatus(ReservationStatus.CANCELLED);
    }

    void complete() {
        changeStatus(ReservationStatus.COMPLETED);
    }

    private void changeStatus(ReservationStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new ReservationConflictException("Cannot change status from " + status + " to " + next);
        }
        status = next;
    }

    public Long getId() { return id; }
    public Long getResourceId() { return resourceId; }
    public Long getUserId() { return userId; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getPurpose() { return purpose; }
    public ReservationStatus getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public Long getDecidedBy() { return decidedBy; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
