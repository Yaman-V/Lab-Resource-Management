package com.lab.resources;

import com.lab.reservations.Reservation;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Read-only access to reservations, which are owned by the reservations slice. */
public interface ResourceReservationReadRepository extends Repository<Reservation, Long> {
    @Query("""
            SELECT new com.lab.resources.ResourceReservationHistoryResponse(
                r.id, u.fullName, r.startTime, r.endTime, r.purpose,
                CAST(r.status AS string), r.rejectionReason, r.decidedAt)
            FROM Reservation r, User u
            WHERE r.userId = u.id AND r.resourceId = :resourceId
            ORDER BY r.startTime DESC, r.id DESC
            """)
    List<ResourceReservationHistoryResponse> findHistoryByResourceId(@Param("resourceId") Long resourceId);

    @Query("""
            SELECT new com.lab.resources.ReservationTimeRange(r.startTime, r.endTime, CAST(r.status AS string))
            FROM Reservation r
            WHERE r.resourceId = :resourceId AND r.startTime < :to AND r.endTime > :from
            """)
    List<ReservationTimeRange> findOverlappingByResourceId(
            @Param("resourceId") Long resourceId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
