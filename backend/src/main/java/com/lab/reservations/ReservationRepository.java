package com.lab.reservations;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByUserIdOrderByStartTimeDesc(Long userId);

    List<Reservation> findByUserIdAndStatusInAndEndTimeAfterOrderByResourceIdAsc(
            Long userId, java.util.Collection<ReservationStatus> statuses, LocalDateTime time);

    Optional<Reservation> findByIdAndUserId(Long id, Long userId);

    boolean existsByResourceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            Long resourceId, ReservationStatus status, LocalDateTime end, LocalDateTime start);
    List<Reservation> findByResourceIdInOrderByStartTimeDesc(java.util.Collection<Long> resourceIds);
    List<Reservation> findByStatusAndEndTimeBefore(ReservationStatus status, LocalDateTime time);     
    List<Reservation> findByResourceIdAndStatusInAndEndTimeAfter(
            Long resourceId, java.util.Collection<ReservationStatus> statuses, LocalDateTime time);
}
