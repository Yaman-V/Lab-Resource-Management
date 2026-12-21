package com.lab.reservations;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservation_history")
public class ReservationHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long reservationId;
    @Enumerated(EnumType.STRING)
    private ReservationStatus fromStatus;
    @Enumerated(EnumType.STRING)
    private ReservationStatus toStatus;
    private Long changedBy;
    @Column(columnDefinition = "text")
    private String note;
    @Column(insertable = false, updatable = false)
    private LocalDateTime changedAt;

    protected ReservationHistory() {}

    /** fromStatus is null for the row written when a reservation is created. */
    ReservationHistory(Long reservationId, ReservationStatus fromStatus, ReservationStatus toStatus,
                       Long changedBy, String note) {
        this.reservationId = reservationId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.note = note;
    }

    public Long getId() { return id; }
    public Long getReservationId() { return reservationId; }
    public ReservationStatus getFromStatus() { return fromStatus; }
    public ReservationStatus getToStatus() { return toStatus; }
    public Long getChangedBy() { return changedBy; }
    public String getNote() { return note; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
