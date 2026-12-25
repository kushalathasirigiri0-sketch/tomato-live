package com.tomato.live.dispatch;

import com.tomato.live.entity.*;
import com.tomato.live.repository.*;
import com.tomato.live.service.LocationStore;
import java.time.Instant;
import java.util.List;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@EnableScheduling
public class DispatchWorker {
    private final OrderRepository orders;
    private final OfferRepository offers;
    private final UserRepository users;
    private final LocationStore store;
    private final TransactionTemplate tx;

    public DispatchWorker(OrderRepository orders, OfferRepository offers,
            UserRepository users, LocationStore store, PlatformTransactionManager manager) {
        this.orders = orders;
        this.offers = offers;
        this.users = users;
        this.store = store;
        this.tx = new TransactionTemplate(manager);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Scheduled(fixedDelay = 1000)
    public void dispatch() {
        offers.expire(Instant.now());
        for (FoodOrder o : orders.findByStatusAndRiderIdIsNull(OrderStatus.READY)) {
            tx.executeWithoutResult(s -> offer(o.getId()));
        }
    }

    private void offer(Long orderId) {
        FoodOrder order = orders.findForUpdate(orderId).orElseThrow();
        if (order.getRiderId() != null || order.getStatus() != OrderStatus.READY
                || offers.existsByOrderIdAndStatus(orderId, "PENDING")) return;
        User place = users.findById(order.getRestaurantId()).orElse(null);
        boolean known = place != null && place.getLat() != null && place.getLng() != null;
        double lat = known ? place.getLat() : 17.385;
        double lng = known ? place.getLng() : 78.4867;
//        System.out.println("Order " + orderId + " nearby riders: " + store.nearest(lat, lng, 5));
        for (Long riderId : store.nearest(lat, lng, 5)) {
            long load = orders.countByRiderIdAndStatusIn(riderId,
                    List.of(OrderStatus.READY, OrderStatus.PICKED_UP))
                    + offers.countByRiderIdAndStatus(riderId, "PENDING");
            if (load < users.findById(riderId).orElseThrow().getCapacity() && !offers.existsByOrderIdAndRiderId(orderId, riderId)) {
                offers.save(new Offer(orderId, riderId));
                return;
            }
        }
    }
}