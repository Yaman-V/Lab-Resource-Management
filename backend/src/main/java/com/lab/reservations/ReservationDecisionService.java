package com.lab.reservations;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.lab.identity.UserStatus;
/** Admin approval and rejection of pending reservations. */
@Service
public class ReservationDecisionService {
    private final ReservationRepository reservations;
    private final ReservationHistoryRepository history;
    private final AvailabilityService availability;
    private final UserRepository users;
    private final EntityManager entityManager;
    private final ReservationSettings settings;

    public ReservationDecisionService(ReservationRepository reservations, ReservationHistoryRepository history,
                                      AvailabilityService availability, UserRepository users,
                                      EntityManager entityManager, ReservationSettings settings) {
        this.reservations = reservations;
        this.history = history;
        this.availability = availability;
        this.users = users;
        this.entityManager = entityManager;
        this.settings = settings;
    }

    @Transactional
    public Reservation approve(Long id, String adminEmail) {
        User admin = admin(adminEmail);
        Reservation reservation = lockForDecision(id, admin);
                User owner = users.findById(reservation.getUserId()).orElseThrow(this::notFound);
        if (owner.getStatus() != UserStatus.ACTIVE || owner.isDeleted()) {
            throw new ReservationConflictException("The user who booked this is blocked or deleted");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!reservation.getStartTime().isAfter(now)) {
            throw new ReservationConflictException("This reservation's start time has passed");
        }
        // The setting may have been turned on after the request was sent.
        if (settings.sameDayOnly()
                && !BookingRules.sameDay(reservation.getStartTime(), reservation.getEndTime())) {
            throw new ReservationConflictException(BookingRules.SAME_DAY_MESSAGE);
        }
        if (!availability.isAvailable(reservation.getResourceId(),
                reservation.getStartTime(), reservation.getEndTime())) {
            throw new ReservationConflictException("The resource is no longer available for this time");
        }
        reservation.approve(admin.getId(), now);
        reservations.saveAndFlush(reservation);
        record(reservation, admin, null);
        return reservation;
    }

    @Transactional
    public Reservation reject(Long id, String adminEmail, String reason) {
        User admin = admin(adminEmail);
        Reservation reservation = lockForDecision(id, admin);
        reservation.reject(admin.getId(), reason, LocalDateTime.now());
        record(reservation, admin, reason);
        return reservation;
    }

    private User admin(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    /** Locks the resource row, then re-reads the reservation and checks it is still pending. */
    private Reservation lockForDecision(Long id, User admin) {
        Reservation reservation = reservations.findById(id).orElseThrow(this::notFound);
        Resource resource = entityManager.find(
                Resource.class, reservation.getResourceId(), LockModeType.PESSIMISTIC_WRITE);
        if (resource == null || (admin.getRole() != Role.SYSTEM_ADMIN
                && !resource.getDepartmentId().equals(admin.getDepartmentId()))) {
            throw notFound();
        }
        entityManager.refresh(reservation);
        if (reservation.getStatus() != ReservationStatus.PENDING_APPROVAL) {
            throw new ReservationConflictException("Only pending reservations can be approved or rejected");
        }
        return reservation;
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found");
    }

    private void record(Reservation reservation, User admin, String note) {
        history.save(new ReservationHistory(reservation.getId(), ReservationStatus.PENDING_APPROVAL,
                reservation.getStatus(), admin.getId(), note));
    }
}
