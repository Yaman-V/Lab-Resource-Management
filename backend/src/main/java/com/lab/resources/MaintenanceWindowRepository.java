package com.lab.resources;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaintenanceWindowRepository extends JpaRepository<MaintenanceWindow, Long> {
    List<MaintenanceWindow> findByResourceIdOrderByStartTimeAsc(Long resourceId);

    // Finds a window only if both its ID and resource ID match. Used before deletion so a request for /resources/7/maintenance/3 can’t delete window 3 if it belongs to a different resource.
    Optional<MaintenanceWindow> findByIdAndResourceId(Long id, Long resourceId);

    // Checks if a maintenance window exists for a given resource within a specified time range.
    boolean existsByResourceIdAndStartTimeLessThanEqualAndEndTimeGreaterThan(
            Long resourceId, LocalDateTime startTime, LocalDateTime endTime);

    @Query("""
            SELECT DISTINCT mw.resourceId
            FROM MaintenanceWindow mw
            WHERE mw.resourceId IN :resourceIds
              AND mw.startTime <= :now
              AND mw.endTime > :now
            """)
    List<Long> findActiveResourceIds(
            @Param("resourceIds") Collection<Long> resourceIds,
            @Param("now") LocalDateTime now);

    @Query("""
            SELECT mw
            FROM MaintenanceWindow mw
            WHERE mw.resourceId = :resourceId
              AND mw.startTime < :requestedEnd
              AND mw.endTime > :requestedStart
            """)
    List<MaintenanceWindow> findOverlapping(
            @Param("resourceId") Long resourceId,
            @Param("requestedStart") LocalDateTime requestedStart,
            @Param("requestedEnd") LocalDateTime requestedEnd);
}
