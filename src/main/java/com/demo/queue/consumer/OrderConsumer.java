package com.demo.queue.consumer;

import com.demo.queue.entity.DeadLetterRecord;
import com.demo.queue.entity.OrderRecord;
import com.demo.queue.model.Order;
import com.demo.queue.repository.DeadLetterRepository;
import com.demo.queue.repository.OrderRecordRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

@Service
public class OrderConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderConsumer.class);

    private final OrderRecordRepository orderRepo;
    private final DeadLetterRepository dlqRepo;
    private final ObjectMapper objectMapper;
    private final AtomicInteger processedCount = new AtomicInteger(0);

    public OrderConsumer(OrderRecordRepository orderRepo,
                         DeadLetterRepository dlqRepo,
                         ObjectMapper objectMapper) {
        this.orderRepo = orderRepo;
        this.dlqRepo = dlqRepo;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = "${app.queues.order.queue}", containerFactory = "rabbitListenerContainerFactory")
    public void processOrder(@Payload Order order) {
        log.info("[CONSUMER] Received order: {}", order);

        if ("FAIL".equals(order.getCustomerName())) {
            log.error("[CONSUMER] Invalid order, rejecting: {}", order.getOrderId());
            throw new IllegalArgumentException("Order validation failed: " + order.getOrderId());
        }

        simulateProcessing(order);

        order.setStatus(Order.OrderStatus.COMPLETED);
        orderRepo.save(OrderRecord.from(order));

        int total = processedCount.incrementAndGet();
        log.info("[CONSUMER] Order completed and saved: {} | Total processed: {}", order.getOrderId(), total);
    }

    @RabbitListener(queues = "${app.queues.order.queue}.dlq")
    public void handleDeadLetter(@Payload Order order) {
        log.warn("[DLQ] Dead letter received: {}", order.getOrderId());

        if (dlqRepo.existsByOrderId(order.getOrderId())) {
            log.warn("[DLQ] Already recorded, skipping: {}", order.getOrderId());
            return;
        }

        dlqRepo.save(DeadLetterRecord.from(
                order.getOrderId(),
                order.getCustomerName(),
                order.getProduct(),
                toJson(order),
                "Order validation failed after max retries"
        ));
        log.warn("[DLQ] Saved to dead_letter_records: {}", order.getOrderId());
    }

    private void simulateProcessing(Order order) {
        try {
            log.debug("[CONSUMER] Processing payment for {}...", order.getOrderId());
            Thread.sleep(300);
            log.debug("[CONSUMER] Updating inventory for {}...", order.getOrderId());
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JacksonException e) {
            return obj.toString();
        }
    }
}
