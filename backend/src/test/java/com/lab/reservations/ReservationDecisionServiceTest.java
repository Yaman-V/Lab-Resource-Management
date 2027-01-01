package com.lab.reservations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReservationDecisionServiceTest {
    private final ReservationRepository reservations = mock(ReservationRepository.class);
    private final ReservationHistoryRepository history = mock(ReservationHistoryRepository.class);
    private final AvailabilityService availability = mock(AvailabilityService.class);
    private final UserRepository users = mock(UserRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final ReservationDecisionService service =
            new ReservationDecisionService(reservations, history, availability, users, entityManager);

    private final LocalDateTime start = LocalDateTime.now().plusDays(1);
    private final Reservation reservation = new Reservation(1L, 2L, start, start.plusHours(1), "Test");

    @BeforeEach
    void setUp() {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn(Role.SYSTEM_ADMIN);
        when(users.findByEmail("admin")).thenReturn(Optional.of(admin));
        when(reservations.findById(5L)).thenReturn(Optional.of(reservation));
        when(entityManager.find(Resource.class, 1L, LockModeType.PESSIMISTIC_WRITE))
                .thenReturn(mock(Resource.class));
            User owner = mock(User.class);
        when(owner.getStatus()).thenReturn(com.lab.identity.UserStatus.ACTIVE);
        when(users.findById(2L)).thenReturn(Optional.of(owner));
            }

    @Test
    void approvesWhenAvailable() {
        when(availability.isAvailable(1L, start, start.plusHours(1))).thenReturn(true);
        assertEquals(ReservationStatus.APPROVED, service.approve(5L, "admin").getStatus());
        verify(history).save(any());
    }

    @Test
    void refusesApprovalWhenUnavailable() {
        assertThrows(ReservationConflictException.class, () -> service.approve(5L, "admin"));
        assertEquals(ReservationStatus.PENDING_APPROVAL, reservation.getStatus());
    }

    @Test
    void rejectsWithReason() {
        assertEquals(ReservationStatus.REJECTED, service.reject(5L, "admin", "Exam week").getStatus());
    }
}
