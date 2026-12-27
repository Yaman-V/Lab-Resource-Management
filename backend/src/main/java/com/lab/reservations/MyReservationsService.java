package com.lab.reservations;

import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import com.lab.resources.ResourceRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Read-only views of the logged-in user's own reservations. */
@Service
@Transactional(readOnly = true)
public class MyReservationsService {
    private final ReservationRepository reservations;
    private final ReservationHistoryRepository history;
    private final ResourceRepository resources;
    private final UserRepository users;

    public MyReservationsService(ReservationRepository reservations, ReservationHistoryRepository history,
                                 ResourceRepository resources, UserRepository users) {
        this.reservations = reservations;
        this.history = history;
        this.resources = resources;
        this.users = users;
    }

    public record Item(Long id, String resourceName, LocalDateTime startTime, LocalDateTime endTime,
                       String purpose, ReservationStatus status, String rejectionReason) {}

    public record Change(ReservationStatus status, LocalDateTime changedAt, String note) {}

    public record Detail(Item reservation, List<Change> history) {}

    public List<Item> list(String email) {
        List<Reservation> mine = reservations.findByUserIdOrderByStartTimeDesc(userId(email));
        Map<Long, String> names = resources
                .findAllById(mine.stream().map(Reservation::getResourceId).distinct().toList())
                .stream().collect(Collectors.toMap(Resource::getId, Resource::getName));
        return mine.stream().map(r -> item(r, names.get(r.getResourceId()))).toList();
    }

    /** Someone else's reservation looks the same as a missing one. */
    public Detail detail(Long id, String email) {
        Reservation r = reservations.findByIdAndUserId(id, userId(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
        String name = resources.findById(r.getResourceId()).map(Resource::getName).orElse(null);
        List<Change> changes = history.findByReservationIdOrderByIdAsc(id).stream()
                .map(h -> new Change(h.getToStatus(), h.getChangedAt(), h.getNote()))
                .toList();
        return new Detail(item(r, name), changes);
    }

    private Long userId(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN))
                .getId();
    }

    private Item item(Reservation r, String resourceName) {
        return new Item(r.getId(), resourceName, r.getStartTime(), r.getEndTime(),
                r.getPurpose(), r.getStatus(), r.getRejectionReason());
    }
}
