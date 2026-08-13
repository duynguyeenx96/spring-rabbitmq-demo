# Spring Boot + RabbitMQ Demo

Demo xử lý đơn hàng (Order Processing) sử dụng message queue.

## Luồng hoạt động

```
REST API → OrderProducer → [order.queue] → OrderConsumer → xử lý
                                    ↓ (lỗi)
                             [order.queue.dlq] → handleDeadLetter
```

## Cấu trúc project

```
spring-rabbitmq-demo/
├── Dockerfile                          # Multi-stage build (Maven → JRE)
├── docker-compose.yml                  # RabbitMQ + Spring Boot
├── pom.xml
└── src/main/java/com/demo/queue/
    ├── QueueDemoApplication.java
    ├── config/
    │   └── RabbitMQConfig.java         # Queue, Exchange, Binding, DLQ
    ├── model/
    │   ├── Order.java
    │   └── ApiResponse.java
    ├── producer/
    │   ├── OrderProducer.java          # Gửi message vào queue
    │   └── OrderController.java        # REST API endpoints
    └── consumer/
        └── OrderConsumer.java          # Lắng nghe + xử lý message
```

## Chạy project

```bash
docker compose up --build
```

## API Endpoints

```bash
# Gửi 1 order
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Nguyen Van A","product":"MacBook","quantity":1,"totalPrice":35000000}'

# Gửi batch nhiều order cùng lúc (mặc định 5)
curl -X POST "http://localhost:8080/api/orders/batch?count=10"

# Test DLQ — order lỗi sẽ bị reject và chuyển vào dead letter queue
curl -X POST http://localhost:8080/api/orders/fail-test
```

## RabbitMQ Management UI

`http://localhost:15672` — login `admin / admin`

## Thiết kế

| Feature | Chi tiết |
|---|---|
| **Dead Letter Queue** | Order lỗi tự động chuyển sang `order.queue.dlq` thay vì bị mất |
| **TTL** | Message hết hạn sau 60s nếu chưa được consume |
| **Concurrent consumers** | 2–5 consumer threads xử lý song song |
| **Prefetch** | Mỗi consumer nhận tối đa 10 message cùng lúc |
| **JSON serialization** | Jackson converter, không dùng Java serialization |
| **Multi-stage Docker** | Build trong Maven image, chạy trong `eclipse-temurin:17-jre-jammy` |
| **Health check** | Docker chỉ khởi động app sau khi RabbitMQ healthy |
