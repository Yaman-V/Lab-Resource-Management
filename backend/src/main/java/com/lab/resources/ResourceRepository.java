package com.lab.resources;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResourceRepository extends JpaRepository<Resource, Long>, JpaSpecificationExecutor<Resource> {
    Optional<Resource> findByIdAndDeletedFalse(Long id);

    /** Locks the row, as booking and approval do, so they wait until this transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Resource r WHERE r.id = :id AND r.deleted = false")
    Optional<Resource> findByIdForUpdate(@Param("id") Long id);

    List<Resource> findByDeletedFalse();

    Optional<Resource> findByIdAndDeletedFalseAndStatusNot(Long id, ResourceStatus status);

    List<Resource> findByDeletedFalseAndStatusNotOrderByNameAsc(ResourceStatus status);

    List<Resource> findByDepartmentIdAndDeletedFalse(Long departmentId);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM reservations r
                WHERE r.resource_id = :resourceId
                  AND r.status = 'APPROVED'
                  AND r.start_time < :windowEnd
                  AND r.end_time > :windowStart
            )
            """, nativeQuery = true)
    boolean hasApprovedReservationOverlap(
            @Param("resourceId") Long resourceId,
            @Param("windowStart") LocalDateTime windowStart,
            @Param("windowEnd") LocalDateTime windowEnd);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM reservations r
                WHERE r.resource_id = :resourceId
                  AND r.status IN ('PENDING_APPROVAL', 'APPROVED')
                  AND r.end_time > :now
            )
            """, nativeQuery = true)
    boolean hasActiveReservations(@Param("resourceId") Long resourceId, @Param("now") LocalDateTime now);
}
