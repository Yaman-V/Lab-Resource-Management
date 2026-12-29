package com.lab.reservations;

/** One line of a reservation's history. */
public class HistoryRow {
    private final String changedAt;
    private final String status;
    private final String note;

    HistoryRow(MyReservationsService.Change change) {
        this.changedAt = ReservationRow.format(change.changedAt());
        this.status = ReservationRow.label(change.status());
        this.note = change.note();
    }

    public String getChangedAt() { return changedAt; }
    public String getStatus() { return status; }
    public String getNote() { return note; }
}
