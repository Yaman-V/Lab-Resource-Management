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
        Resource resource = entityManager.find(
                Resource.class, reservation.getResourceId(), LockModeType.PESSIMISTIC_WRITE);
        entityManager.refresh(reservation);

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

        ReservationStatus previous = reservation.getStatus();
        reservation.cancel();
        history.save(new ReservationHistory(reservation.getId(), previous,
                reservation.getStatus(), user.getId(), null));
        return reservation;
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found");
    }
}
