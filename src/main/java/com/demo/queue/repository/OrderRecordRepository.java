package com.demo.queue.repository;

import com.demo.queue.entity.OrderRecord;
import com.demo.queue.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRecordRepository extends JpaRepository<OrderRecord, Long> {
    Optional<OrderRecord> findByOrderId(String orderId);
    List<OrderRecord> findByStatus(Order.OrderStatus status);
}
