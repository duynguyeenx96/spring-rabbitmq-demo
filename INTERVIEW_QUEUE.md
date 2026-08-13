# Câu hỏi phỏng vấn về Message Queue

---

## 1. Message Queue là gì? Tại sao cần dùng?

**Message Queue là hàng đợi trung gian** giữa hai service, cho phép giao tiếp bất đồng bộ (async).

**Tại sao cần:**
- **Decoupling**: Producer không cần biết Consumer đang chạy hay không.
- **Tăng khả năng chịu tải**: Consumer bị chậm thì message nằm chờ trong queue, không làm Producer fail.
- **Tăng resilience**: Broker lưu message, Consumer crash rồi khởi động lại vẫn xử lý được.
- **Scale độc lập**: Có thể tăng số Consumer mà không đụng Producer.

**Ví dụ thực tế:** User đặt hàng → gửi message vào queue → các service (email, inventory, billing) xử lý độc lập, không block nhau.

---

## 2. Phân biệt synchronous và asynchronous communication

| | Synchronous | Asynchronous |
|---|---|---|
| Cơ chế | Gọi → chờ → nhận kết quả | Gửi → tiếp tục, không chờ |
| Ví dụ | REST API, gRPC | Message Queue, Event |
| Coupling | Tight (cả hai phải up cùng lúc) | Loose |
| Latency | Thấp | Có delay |
| Use case | Cần kết quả ngay | Tác vụ nặng, fire-and-forget |

---

## 3. Exchange trong RabbitMQ là gì? Có mấy loại?

**Exchange** là router trung gian — Producer gửi message vào Exchange, Exchange quyết định forward vào Queue nào dựa theo **Routing Key** và **Binding**.

**4 loại Exchange:**

| Loại | Cơ chế | Use case |
|---|---|---|
| **Direct** | Khớp routing key chính xác | Điều hướng đến queue cụ thể |
| **Topic** | Khớp pattern (`*` = 1 từ, `#` = nhiều từ) | Log routing theo level/service |
| **Fanout** | Broadcast tới tất cả queue đang bind | Notification, event broadcast |
| **Headers** | So khớp theo message header | Routing phức tạp theo metadata |

---

## 4. Dead Letter Queue (DLQ) là gì? Khi nào message vào DLQ?

**DLQ** là queue đặc biệt chứa các message không thể xử lý được.

**Message vào DLQ khi:**
- Bị **reject** (`basic.reject` / `basic.nack`) với `requeue=false`
- Hết số lần **retry** (max-attempts exhausted)
- Hết **TTL** (time-to-live) mà chưa được consume
- Queue đầy (`x-max-length` bị vượt)

**Tại sao cần DLQ:**
- Không để mất message quan trọng
- Cho phép debug và retry thủ công
- Alert ops team khi có vấn đề hệ thống

---

## 5. At-most-once, At-least-once, Exactly-once delivery là gì?

| | Mô tả | Có thể mất message | Có thể trùng message |
|---|---|---|---|
| **At-most-once** | Gửi 1 lần, không retry | Có | Không |
| **At-least-once** | Retry đến khi ACK | Không | Có |
| **Exactly-once** | Đảm bảo đúng 1 lần | Không | Không |

- **RabbitMQ**: mặc định at-least-once (cần consumer idempotent)
- **Kafka**: hỗ trợ exactly-once qua idempotent producer + transactional API
- **IBM MQ**: exactly-once qua XA transaction

**Idempotency quan trọng:** Consumer phải xử lý trùng message mà không gây side effect — ví dụ kiểm tra `orderId` đã tồn tại trong DB trước khi insert.

---

## 6. ACK và NACK là gì? Khi nào dùng?

- **ACK (Acknowledge):** Consumer báo Broker "đã xử lý xong, xóa message đi".
- **NACK (Negative Acknowledge):** Consumer báo "xử lý thất bại".
  - `requeue=true`: message quay lại đầu queue → nguy cơ infinite loop
  - `requeue=false`: message bị reject → vào DLQ nếu có cấu hình

**Best practice:** Chỉ ACK sau khi xử lý hoàn toàn xong (kể cả ghi DB). Không ACK trước khi xử lý.

---

## 7. RabbitMQ khác Kafka thế nào?

| | RabbitMQ | Kafka |
|---|---|---|
| Mô hình | Message Queue (push) | Event Log (pull) |
| Message sau khi consume | Bị xóa | Giữ theo retention period |
| Replay | Không thể | Có thể seek offset |
| Ordering | Không đảm bảo khi nhiều consumer | Đảm bảo trong cùng partition |
| Throughput | ~100k msg/s | ~1M+ msg/s |
| Use case | Task queue, job dispatch | Event streaming, audit log |

**Chọn RabbitMQ khi:** cần routing linh hoạt, message xử lý 1 lần, hệ thống vừa.
**Chọn Kafka khi:** cần replay, throughput cao, lưu event lâu dài.

---

## 8. Làm sao đảm bảo message không bị mất trong RabbitMQ?

**Phía Producer:**
- Dùng **Publisher Confirms**: Broker xác nhận đã nhận message
- Dùng **Persistent delivery mode** (`deliveryMode=2`): message được ghi xuống disk

**Phía Queue:**
- Khai báo queue **durable=true**: queue tồn tại sau khi Broker restart

**Phía Consumer:**
- **Manual ACK**: chỉ ACK sau khi xử lý xong, không dùng auto-ack
- Cấu hình **DLQ**: message lỗi không bị mất mà chuyển sang DLQ

---

## 9. Prefetch Count là gì? Ảnh hưởng thế nào đến hiệu năng?

**Prefetch Count** giới hạn số message Broker đẩy xuống Consumer cùng lúc mà chưa được ACK.

```
prefetch=1  → Consumer xử lý xong 1 cái mới nhận cái tiếp → throughput thấp, fair dispatch
prefetch=10 → Consumer nhận sẵn 10 cái → throughput cao hơn
prefetch=0  → Không giới hạn → Consumer có thể bị overwhelm
```

**Cài quá thấp:** Consumer idle vì chờ Broker. **Cài quá cao:** Consumer bị quá tải, message tồn đọng trong memory.

**Rule of thumb:** Bắt đầu với `prefetch = 2x số thread`, rồi benchmark điều chỉnh.

---

## 10. Exponential Backoff trong retry là gì?

Thay vì retry liên tục (gây load), **Exponential Backoff** tăng dần thời gian chờ giữa các lần retry:

```
Lần 1: thất bại → chờ 3s
Lần 2: thất bại → chờ 6s   (x2)
Lần 3: thất bại → chờ 12s  (x2)
Lần 4: thất bại → chờ 24s  (x2)
Lần 5: thất bại → DLQ
```

**Tại sao cần:** Tránh hammer vào service đang bị quá tải (ví dụ DB đang recover). Cho hệ thống thời gian tự phục hồi.

**Jitter:** Thực tế nên thêm random jitter vào delay để tránh thundering herd (nhiều consumer cùng retry đúng 1 thời điểm).

---

## 11. Khi nào nên dùng Fanout Exchange thay vì Direct?

**Direct:** 1 message → 1 queue cụ thể (theo routing key)
**Fanout:** 1 message → tất cả queue đang bind (bỏ qua routing key)

**Dùng Fanout khi** cùng 1 event cần nhiều service xử lý độc lập:

```
OrderCreated event → Fanout Exchange → email.queue     (gửi email)
                                    → inventory.queue  (trừ kho)
                                    → analytics.queue  (ghi log)
```

Nếu dùng Direct, Producer phải biết tên từng queue và gửi 3 lần — vi phạm nguyên tắc decoupling.

---

## 12. Consumer Group trong Kafka là gì? Tương đương gì trong RabbitMQ?

**Kafka Consumer Group:** Nhiều consumer cùng group cùng đọc 1 topic, mỗi partition chỉ được đọc bởi 1 consumer trong group — scale out mà không đọc trùng.

**RabbitMQ tương đương:** Nhiều consumer cùng lắng nghe 1 queue — Broker tự phân phối message (round-robin). Không có khái niệm partition.

| | Kafka | RabbitMQ |
|---|---|---|
| Scale bằng | Tăng partition + consumer | Tăng consumer vào cùng queue |
| Giới hạn | Consumer ≤ số partition | Không giới hạn consumer |

---

## 13. Làm thế nào xử lý message ordering khi có nhiều Consumer?

**Vấn đề:** Nếu có 2 consumer xử lý song song, message sau có thể xong trước message trước.

**Giải pháp:**
1. **Dùng 1 consumer duy nhất** cho queue cần ordering (hi sinh throughput)
2. **Partition by key** (Kafka): message cùng key luôn vào cùng partition → cùng consumer
3. **Sequence number + re-ordering buffer**: Consumer đánh số thứ tự, buffer lại rồi xử lý theo đúng thứ tự
4. **Chấp nhận out-of-order**, thiết kế xử lý idempotent và commutative

---

## 14. Sự khác biệt giữa Queue và Topic?

| | Queue | Topic |
|---|---|---|
| Mô hình | Point-to-point | Publish-Subscribe |
| Message | Chỉ 1 consumer nhận | Nhiều subscriber cùng nhận |
| Ví dụ | Task processing | Event notification |
| RabbitMQ | Queue + Direct Exchange | Queue + Fanout/Topic Exchange |
| Kafka | Partition | Topic |

---

## 15. Trong project thực tế, bạn thiết kế queue như thế nào?

**Câu trả lời tham khảo:**

1. **Xác định boundary**: mỗi domain (Order, User, Payment) có Exchange riêng
2. **Đặt tên rõ ràng**: `order.exchange`, `order.queue`, `order.routing.key`
3. **Luôn có DLQ**: mọi queue đều cấu hình `x-dead-letter-exchange`
4. **Cấu hình TTL**: tránh message tồn đọng vô hạn
5. **Idempotent consumer**: kiểm tra duplicate trước khi xử lý
6. **Monitor**: alert khi DLQ có message, theo dõi queue depth
7. **Retry có giới hạn**: dùng Exponential Backoff, không retry vô hạn
