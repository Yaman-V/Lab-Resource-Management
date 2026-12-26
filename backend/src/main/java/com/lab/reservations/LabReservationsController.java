package com.lab.reservations;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import com.lab.resources.ResourceRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Reservations of the resources this admin manages. */
@RestController
@RequestMapping("/api/lab/reservations")
@PreAuthorize("hasAnyRole('LAB_ADMIN', 'SYSTEM_ADMIN')")
public class LabReservationsController {
    private final ReservationRepository reservations;
    private final ResourceRepository resources;
    private final UserRepository users;

    public LabReservationsController(ReservationRepository reservations, ResourceRepository resources,
                                     UserRepository users) {
        this.reservations = reservations;
        this.resources = resources;
        this.users = users;
    }

    public record Item(Long id, String resourceName, String userName, LocalDateTime startTime,
                       LocalDateTime endTime, String purpose, ReservationStatus status) {}

    @GetMapping
    public List<Item> list(Authentication auth) {
        User admin = users.findByEmail(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        List<Resource> managed = admin.getRole() == Role.SYSTEM_ADMIN
                ? resources.findByDeletedFalse()
                : resources.findByDepartmentIdAndDeletedFalse(admin.getDepartmentId());
        Map<Long, String> resourceNames = managed.stream()
                .collect(Collectors.toMap(Resource::getId, Resource::getName));
        List<Reservation> found = reservations.findByResourceIdInOrderByStartTimeDesc(resourceNames.keySet());
        Map<Long, String> userNames = users
                .findAllById(found.stream().map(Reservation::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, User::getFullName));
        return found.stream()
                .map(r -> new Item(r.getId(), resourceNames.get(r.getResourceId()), userNames.get(r.getUserId()),
                        r.getStartTime(), r.getEndTime(), r.getPurpose(), r.getStatus()))
                .toList();
    }
}
