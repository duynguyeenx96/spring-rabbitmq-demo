package com.demo.queue.entity;

import com.demo.queue.model.Order;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "order_records")
public class OrderRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String orderId;

    private String customerName;
    private String product;
    private int quantity;
    private double totalPrice;

    @Enumerated(EnumType.STRING)
    private Order.OrderStatus status;

    private LocalDateTime createdAt;
    private LocalDateTime processedAt;

    public static OrderRecord from(Order order) {
        OrderRecord r = new OrderRecord();
        r.orderId = order.getOrderId();
        r.customerName = order.getCustomerName();
        r.product = order.getProduct();
        r.quantity = order.getQuantity();
        r.totalPrice = order.getTotalPrice();
        r.status = order.getStatus();
        r.createdAt = order.getCreatedAt();
        r.processedAt = LocalDateTime.now();
        return r;
    }

    public Long getId() { return id; }
    public String getOrderId() { return orderId; }
    public String getCustomerName() { return customerName; }
    public String getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public double getTotalPrice() { return totalPrice; }
    public Order.OrderStatus getStatus() { return status; }
    public void setStatus(Order.OrderStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getProcessedAt() { return processedAt; }
}
