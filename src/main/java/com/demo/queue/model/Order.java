package com.demo.queue.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Setter
@Getter
public class Order {

    private String orderId;
    private String customerName;
    private String product;
    private int quantity;
    private double totalPrice;
    private OrderStatus status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public enum OrderStatus {
        PENDING, PROCESSING, COMPLETED, FAILED
    }

    public Order() {}

    public Order(String orderId, String customerName, String product, int quantity, double totalPrice) {
        this.orderId = orderId;
        this.customerName = customerName;
        this.product = product;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.status = OrderStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return "Order{orderId='" + orderId + "', customer='" + customerName +
               "', product='" + product + "', qty=" + quantity +
               ", price=" + totalPrice + ", status=" + status + "}";
    }
}
