package com.lab.reservations;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** The owner may cancel before the start time; the resource's admins may cancel at any time. */
@Service
public class ReservationCancelService {
    private final ReservationRepository reservations;
    private final ReservationHistoryRepository history;
    private final UserRepository users;
    private final EntityManager entityManager;

    public ReservationCancelService(ReservationRepository reservations, ReservationHistoryRepository history,
                                    UserRepository users, EntityManager entityManager) {
        this.reservations = reservations;
        this.history = history;
        this.users = users;
        this.entityManager = entityManager;
    }

    @Transactional
    public Reservation cancel(Long id, String email) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        Reservation reservation = reservations.findById(id).orElseThrow(this::notFound);

        // Same lock as approval, so a cancel and an approve cannot overwrite each other.
        Resource resource = lock(reservation);

        boolean admin = user.getRole() == Role.SYSTEM_ADMIN
                || (user.getRole() == Role.LAB_ADMIN && resource != null
                        && resource.getDepartmentId().equals(user.getDepartmentId()));
        if (!admin) {
            if (!reservation.getUserId().equals(user.getId())) {
                throw notFound();
            }
            if (!reservation.getStartTime().isAfter(LocalDateTime.now())) {
                throw new ReservationConflictException("You can only cancel before the start time");
            }
        }

        cancel(reservation, user.getId(), null);
        return reservation;
    }

    /**
     * Frees everything a blocked or deleted user still holds: pending and approved reservations that have not ended.
     * Called by Identity inside its own transaction, so the account change and the cancellations succeed or fail together.
     */
    @Transactional
    public void cancelActiveOf(Long userId, Long adminId, String note) {
        List<Reservation> active = reservations.findByUserIdAndStatusInAndEndTimeAfterOrderByResourceIdAsc(
                userId, List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED), LocalDateTime.now());
        for (Reservation reservation : active) {
            lock(reservation);
            // It may have been rejected, cancelled or completed while we waited for the lock.
            if (reservation.getStatus().canTransitionTo(ReservationStatus.CANCELLED)) {
                cancel(reservation, adminId, note);
            }
        }
    }
        /** Cancels pending and approved reservations that have not ended, for a resource being deleted. */
    @Transactional
    public void cancelActiveForResource(Long resourceId, String adminEmail) {
        Long adminId = users.findByEmail(adminEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN))
                .getId();
        // Lock first, so a booking or approval cannot slip in while we cancel.
        entityManager.find(Resource.class, resourceId, LockModeType.PESSIMISTIC_WRITE);
        for (Reservation reservation : reservations.findByResourceIdAndStatusInAndEndTimeAfter(
                resourceId, List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED),
                LocalDateTime.now())) {
            entityManager.refresh(reservation);
            if (reservation.getStatus().canTransitionTo(ReservationStatus.CANCELLED)) {
                cancel(reservation, adminId, "Resource deleted");
            }
        }
    }

    private Resource lock(Reservation reservation) {
        Resource resource = entityManager.find(
                Resource.class, reservation.getResourceId(), LockModeType.PESSIMISTIC_WRITE);
        entityManager.refresh(reservation);
        return resource;
    }

    private void cancel(Reservation reservation, Long changedBy, String note) {
        ReservationStatus previous = reservation.getStatus();
        reservation.cancel();
        history.save(new ReservationHistory(reservation.getId(), previous,
                reservation.getStatus(), changedBy, note));
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found");
    }
}
