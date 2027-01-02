package com.lab.reservations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.Resource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ReservationCancelServiceTest {
    private final ReservationRepository reservations = mock(ReservationRepository.class);
    private final ReservationHistoryRepository history = mock(ReservationHistoryRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final ReservationCancelService service = new ReservationCancelService(
            reservations, history, users, entityManager);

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
    void cancelsActiveBookingsOfDeletedResource() {
        Reservation reservation = booking(LocalDateTime.now().plusDays(1), 2L);
        when(reservations.findByResourceIdAndStatusInAndEndTimeAfter(eq(1L), any(), any()))
                .thenReturn(java.util.List.of(reservation));
        service.cancelActiveForResource(1L, "me");
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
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

    @Test
    void cancelsPendingAndApprovedReservationsOfAnInactiveUser() {
        Reservation pending = active();
        Reservation approved = active();
        approved.approve(9L, LocalDateTime.now());
        storeActive(pending, approved);

        service.cancelActiveOf(2L, 9L, "The user was blocked");

        assertEquals(ReservationStatus.CANCELLED, pending.getStatus());
        assertEquals(ReservationStatus.CANCELLED, approved.getStatus());
        verify(history, times(2)).save(argThat(row -> row.getToStatus() == ReservationStatus.CANCELLED
                && row.getChangedBy() == 9L && row.getNote().equals("The user was blocked")));
    }

    @Test
    void skipsAReservationRejectedWhileWaitingForTheLock() {
        Reservation reservation = active();
        storeActive(reservation);
        doAnswer(call -> {
            reservation.reject(9L, "Reserved", LocalDateTime.now());
            return null;
        }).when(entityManager).refresh(reservation);

        service.cancelActiveOf(2L, 9L, "The user was blocked");

        assertEquals(ReservationStatus.REJECTED, reservation.getStatus());
        verifyNoInteractions(history);
    }

    @Test
    void recordsTheAdminAndReasonForEveryBookingOfADeletedResource() {
        Reservation pending = active();
        Reservation approved = active();
        approved.approve(9L, LocalDateTime.now());
        storeActiveOfResource(pending, approved);

        service.cancelActiveForResource(1L, "admin");

        assertEquals(ReservationStatus.CANCELLED, pending.getStatus());
        assertEquals(ReservationStatus.CANCELLED, approved.getStatus());
        for (ReservationStatus from : List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED)) {
            verify(history).save(argThat(row -> row.getFromStatus() == from
                    && row.getToStatus() == ReservationStatus.CANCELLED
                    && row.getChangedBy() == 9L && row.getNote().equals("Resource deleted")));
        }
    }

    @Test
    void locksTheDeletedResourceBeforeLookingForItsBookings() {
        storeActiveOfResource(active());

        service.cancelActiveForResource(1L, "admin");

        var order = inOrder(entityManager, reservations);
        order.verify(entityManager).find(Resource.class, 1L, LockModeType.PESSIMISTIC_WRITE);
        order.verify(reservations).findByResourceIdAndStatusInAndEndTimeAfter(any(), any(), any());
    }

    private void storeActiveOfResource(Reservation... active) {
        User admin = mock(User.class);
        when(admin.getId()).thenReturn(9L);
        when(users.findByEmail("admin")).thenReturn(Optional.of(admin));
        when(reservations.findByResourceIdAndStatusInAndEndTimeAfter(eq(1L),
                eq(List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED)), any()))
                .thenReturn(List.of(active));
    }

    private static Reservation active() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        return new Reservation(1L, 2L, start, start.plusHours(1), "Test");
    }

    private void storeActive(Reservation... active) {
        when(reservations.findByUserIdAndStatusInAndEndTimeAfterOrderByResourceIdAsc(eq(2L),
                eq(List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED)), any()))
                .thenReturn(List.of(active));
    }
}
