package com.lab.resources;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaintenanceWindowRepository extends JpaRepository<MaintenanceWindow, Long> {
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
