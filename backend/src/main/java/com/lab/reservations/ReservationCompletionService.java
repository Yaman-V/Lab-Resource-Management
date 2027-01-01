package com.lab.reservations;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Completes approved reservations, automatically after they end or manually by an admin. */
@Service
public class ReservationCompletionService {
    private final ReservationRepository reservations;
    private final ReservationHistoryRepository history;
    private final UserRepository users;
    private final EntityManager entityManager;

    public ReservationCompletionService(ReservationRepository reservations, ReservationHistoryRepository history,
                                        UserRepository users, EntityManager entityManager) {
        this.reservations = reservations;
        this.history = history;
        this.users = users;
        this.entityManager = entityManager;
    }

    /** Runs every minute. */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void completeEnded() {
              var ended = new java.util.ArrayList<>(reservations.findByStatusAndEndTimeBefore(
                ReservationStatus.APPROVED, LocalDateTime.now()));
        ended.sort(java.util.Comparator.comparing(Reservation::getResourceId));
        for (Reservation r : ended) {
            lock(r);
            if (r.getStatus() == ReservationStatus.APPROVED) {
                complete(r, null, "Completed automatically");
            }
        }
    }

    @Transactional
    public Reservation completeByAdmin(Long id, String email) {
        User admin = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        Reservation r = reservations.findById(id).orElseThrow(this::notFound);
        Resource resource = lock(r);
        if (admin.getRole() != Role.SYSTEM_ADMIN
                && (resource == null || !resource.getDepartmentId().equals(admin.getDepartmentId()))) {
            throw notFound();
        }
        if (r.getStartTime().isAfter(LocalDateTime.now())) {
            throw new ReservationConflictException("This reservation has not started yet");
        }
        complete(r, admin.getId(), null);
        return r;
    }

    private Resource lock(Reservation r) {
        Resource resource = entityManager.find(
                Resource.class, r.getResourceId(), LockModeType.PESSIMISTIC_WRITE);
        entityManager.refresh(r);
        return resource;
    }

    private void complete(Reservation r, Long changedBy, String note) {
        ReservationStatus previous = r.getStatus();
        r.complete();
        history.save(new ReservationHistory(r.getId(), previous, r.getStatus(), changedBy, note));
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found");
    }
}
