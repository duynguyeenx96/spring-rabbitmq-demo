package com.demo.queue.producer;

import com.demo.queue.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class OrderProducer {

    private static final Logger log = LoggerFactory.getLogger(OrderProducer.class);

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.queues.order.exchange}")
    private String orderExchange;

    @Value("${app.queues.order.routing-key}")
    private String orderRoutingKey;

    public OrderProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendOrder(Order order) {
        log.info("[PRODUCER] Sending order to queue: {}", order);
        rabbitTemplate.convertAndSend(orderExchange, orderRoutingKey, order);
        log.info("[PRODUCER] Order sent successfully: orderId={}", order.getOrderId());
    }
}
