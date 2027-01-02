package com.lab.reservations;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import com.lab.resources.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {
    private final EntityManager entityManager;
    private final UserRepository users;
    private final ReservationRepository reservations;
    private final ReservationHistoryRepository history;
    private final AvailabilityService availability;
    private final ReservationSettings settings;

    public ReservationService(EntityManager entityManager, UserRepository users,
                              ReservationRepository reservations, ReservationHistoryRepository history,
                              AvailabilityService availability, ReservationSettings settings) {
        this.entityManager = entityManager;
        this.users = users;
        this.reservations = reservations;
        this.history = history;
        this.availability = availability;
        this.settings = settings;
    }

    @Transactional
    public ReservationResponse submit(String email, ReservationRequest request) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        BookingRules.check(request.startTime(), request.endTime(), LocalDateTime.now(),
                settings.slotMinutes(), settings.maxBookingHours(), settings.sameDayOnly());

        // SELECT ... FOR UPDATE: other transactions locking this resource wait until we commit.
        Resource resource = entityManager.find(Resource.class, request.resourceId(), LockModeType.PESSIMISTIC_WRITE);
        if (resource == null || resource.isDeleted()) {
            throw new ResourceNotFoundException(request.resourceId());
        }
        // Students only book their own department's resources, the same rule as search.
        if (user.getRole() == Role.STUDENT && !resource.getDepartmentId().equals(user.getDepartmentId())) {
            throw new ResourceNotFoundException(request.resourceId());
        }
        // Checked only after the lock, so the answer cannot go stale before we save.
        if (!availability.isAvailable(resource.getId(), request.startTime(), request.endTime())) {
            throw new ReservationConflictException("The resource is not available at that time");
        }

        Reservation saved = reservations.save(new Reservation(resource.getId(), user.getId(),
                request.startTime(), request.endTime(), request.purpose().trim()));
        history.save(new ReservationHistory(saved.getId(), null, saved.getStatus(), user.getId(), null));
        return ReservationResponse.from(saved);
    }
}
