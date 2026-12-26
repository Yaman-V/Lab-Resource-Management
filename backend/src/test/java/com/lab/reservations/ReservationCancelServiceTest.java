package com.lab.reservations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ReservationCancelServiceTest {
    private final ReservationRepository reservations = mock(ReservationRepository.class);
    private final ReservationHistoryRepository history = mock(ReservationHistoryRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ReservationCancelService service = new ReservationCancelService(
            reservations, history, users, mock(EntityManager.class));

    private Reservation booking(LocalDateTime start, long currentUserId) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(currentUserId);
        when(user.getRole()).thenReturn(Role.STUDENT);
        when(users.findByEmail("me")).thenReturn(Optional.of(user));
        Reservation reservation = new Reservation(1L, 2L, start, start.plusHours(1), "Test");
        when(reservations.findById(5L)).thenReturn(Optional.of(reservation));
        return reservation;
    }

    @Test
    void ownerCancelsBeforeStart() {
        booking(LocalDateTime.now().plusDays(1), 2L);
        assertEquals(ReservationStatus.CANCELLED, service.cancel(5L, "me").getStatus());
        verify(history).save(any());
    }

    @Test
    void ownerCannotCancelAfterStart() {
        booking(LocalDateTime.now().minusHours(1), 2L);
        assertThrows(ReservationConflictException.class, () -> service.cancel(5L, "me"));
    }

    @Test
    void otherStudentCannotCancel() {
        Reservation reservation = booking(LocalDateTime.now().plusDays(1), 3L);
        assertThrows(ResponseStatusException.class, () -> service.cancel(5L, "me"));
        assertEquals(ReservationStatus.PENDING_APPROVAL, reservation.getStatus());
    }
}
