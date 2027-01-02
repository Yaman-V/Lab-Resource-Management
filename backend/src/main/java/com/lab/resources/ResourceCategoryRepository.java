package com.lab.resources;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResourceCategoryRepository extends JpaRepository<ResourceCategory, Long> {
    List<ResourceCategory> findAllByOrderByNameAsc();

    /** Locks the row, so the category cannot be deleted while a resource is being saved with it. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT c FROM ResourceCategory c WHERE c.id = :id")
    Optional<ResourceCategory> findByIdForShare(@Param("id") Long id);
}
