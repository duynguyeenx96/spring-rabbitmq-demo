package com.demo.queue.repository;

import com.demo.queue.entity.DeadLetterRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeadLetterRepository extends JpaRepository<DeadLetterRecord, Long> {
    List<DeadLetterRecord> findByStatus(DeadLetterRecord.DlqStatus status);
    boolean existsByOrderId(String orderId);
}
