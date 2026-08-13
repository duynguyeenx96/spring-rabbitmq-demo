package com.demo.queue.producer;

import com.demo.queue.model.ApiResponse;
import com.demo.queue.model.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderProducer orderProducer;

    public OrderController(OrderProducer orderProducer) {
        this.orderProducer = orderProducer;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Order>> placeOrder(@RequestBody Order request) {
        String orderId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Order order = new Order(
                orderId,
                request.getCustomerName(),
                request.getProduct(),
                request.getQuantity(),
                request.getTotalPrice()
        );

        orderProducer.sendOrder(order);
        return ResponseEntity.accepted()
                .body(ApiResponse.ok("Order queued for processing", order));
    }

    // Gửi nhiều order cùng lúc để test throughput
    @PostMapping("/batch")
    public ResponseEntity<ApiResponse<Map<String, Object>>> placeBatch(
            @RequestParam(defaultValue = "5") int count) {

        for (int i = 1; i <= count; i++) {
            Order order = new Order(
                    "BATCH-" + String.format("%03d", i),
                    "Customer " + i,
                    "Product " + (char) ('A' + (i % 5)),
                    i,
                    i * 99.0
            );
            orderProducer.sendOrder(order);
        }

        return ResponseEntity.accepted()
                .body(ApiResponse.ok(count + " orders queued",
                        Map.of("queued", count)));
    }

    // Test DLQ: gửi order với tên "FAIL" để consumer ném lỗi
    @PostMapping("/fail-test")
    public ResponseEntity<ApiResponse<Order>> failTest() {
        Order order = new Order("FAIL-001", "FAIL", "BadProduct", 0, -1.0);
        orderProducer.sendOrder(order);
        return ResponseEntity.accepted()
                .body(ApiResponse.ok("Failure test order sent (will go to DLQ)", order));
    }
}
