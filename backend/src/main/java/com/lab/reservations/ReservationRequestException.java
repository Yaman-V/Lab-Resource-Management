package com.lab.reservations;

public class ReservationRequestException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ReservationRequestException(String message) {
        super(message);
    }
}
