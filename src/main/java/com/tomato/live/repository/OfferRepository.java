package com.tomato.live.repository;

import com.tomato.live.entity.Offer;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface OfferRepository extends JpaRepository<Offer, Long> {
    boolean existsByOrderIdAndStatus(Long orderId, String status);
    boolean existsByOrderIdAndRiderId(Long orderId, Long riderId);
    long countByRiderIdAndStatus(Long riderId, String status);
    List<Offer> findByRiderIdAndStatusAndExpiresAtAfter(Long riderId, String status, Instant now);

    @Transactional
    @Modifying
    @Query("update Offer o set o.status = 'EXPIRED' where o.status = 'PENDING' and o.expiresAt < :now")
    void expire(@Param("now") Instant now);
}