package com.demo.queue.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "dead_letter_records")
public class DeadLetterRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String orderId;

    private String customerName;
    private String product;

    @Column(columnDefinition = "TEXT")
    private String payload;    // raw JSON để debug

    @Column(columnDefinition = "TEXT")
    private String failReason;

    private LocalDateTime failedAt;

    @Enumerated(EnumType.STRING)
    private DlqStatus status;

    public enum DlqStatus {
        PENDING,    // chờ xử lý thủ công
        RESOLVED,   // đã xử lý xong
        DISCARDED   // bỏ qua
    }

    public static DeadLetterRecord from(String orderId, String customerName,
                                        String product, String payload, String failReason) {
        DeadLetterRecord r = new DeadLetterRecord();
        r.orderId = orderId;
        r.customerName = customerName;
        r.product = product;
        r.payload = payload;
        r.failReason = failReason;
        r.failedAt = LocalDateTime.now();
        r.status = DlqStatus.PENDING;
        return r;
    }

    public Long getId() { return id; }
    public String getOrderId() { return orderId; }
    public String getCustomerName() { return customerName; }
    public String getProduct() { return product; }
    public String getPayload() { return payload; }
    public String getFailReason() { return failReason; }
    public LocalDateTime getFailedAt() { return failedAt; }
    public DlqStatus getStatus() { return status; }
    public void setStatus(DlqStatus status) { this.status = status; }
}
