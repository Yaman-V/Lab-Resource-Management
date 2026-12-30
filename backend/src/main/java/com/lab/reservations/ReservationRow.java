package com.lab.reservations;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** One reservation as a page shows it. JSP cannot read records, so this is a plain class. */
public class ReservationRow {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Long id;
    private final String resourceName;
    private final String userName;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final String purpose;
    private final ReservationStatus status;
    private final String rejectionReason;

    ReservationRow(Long id, String resourceName, String userName, LocalDateTime start, LocalDateTime end,
                   String purpose, ReservationStatus status, String rejectionReason) {
        this.id = id;
        this.resourceName = resourceName;
        this.userName = userName;
        this.start = start;
        this.end = end;
        this.purpose = purpose;
        this.status = status;
        this.rejectionReason = rejectionReason;
    }

    static String format(LocalDateTime time) {
        return time == null ? "" : time.format(FORMAT);
    }

    static String label(ReservationStatus status) {
        return status.name().replace('_', ' ').toLowerCase();
    }

    public Long getId() { return id; }
    public String getResourceName() { return resourceName; }
    public String getUserName() { return userName; }
    public String getStart() { return format(start); }
    public String getEnd() { return format(end); }
    public String getPurpose() { return purpose; }
    public String getStatus() { return label(status); }
    public String getRejectionReason() { return rejectionReason; }

    public boolean isPending() { return status == ReservationStatus.PENDING_APPROVAL; }
    public boolean isActive() { return isPending() || status == ReservationStatus.APPROVED; }
    public boolean isUpcoming() { return start.isAfter(LocalDateTime.now()); }
    public boolean isCompletable() { return status == ReservationStatus.APPROVED && !isUpcoming(); }
}
