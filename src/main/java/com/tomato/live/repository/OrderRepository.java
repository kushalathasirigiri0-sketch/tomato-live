package com.tomato.live.repository;

import com.tomato.live.entity.FoodOrder;
import com.tomato.live.entity.OrderStatus;
import java.util.List;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<FoodOrder, Long> {

    Optional<FoodOrder> findByIdempotencyKey(String key);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from FoodOrder o where o.id = :id")
    Optional<FoodOrder> findForUpdate(@Param("id") Long id);
    List<FoodOrder> findByStatusAndRiderIdIsNull(OrderStatus status);
    long countByRiderIdAndStatusIn(Long riderId, List<OrderStatus> statuses);
    List<FoodOrder> findByRiderId(Long riderId);
}