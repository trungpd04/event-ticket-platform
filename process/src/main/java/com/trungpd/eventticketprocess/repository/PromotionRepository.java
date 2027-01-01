package com.trungpd.eventticketprocess.repository;

import com.trungpd.eventticketprocess.domain.Promotion;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Promotion p SET p.usedCount = p.usedCount + 1, p.updatedAt = CURRENT_TIMESTAMP WHERE p.id = :id AND p.usedCount < p.usageLimit")
    int incrementUsedCount(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Promotion p SET p.usedCount = CASE WHEN p.usedCount > 0 THEN p.usedCount - 1 ELSE 0 END, p.updatedAt = CURRENT_TIMESTAMP WHERE p.id = :id")
    int decrementUsedCount(@Param("id") Long id);
}
