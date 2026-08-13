package com.demo.queue.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "app")
public class QueueProperties {

    // app.queues.order, app.queues.user, app.queues.receipt...
    private Map<String, QueueDef> queues = new LinkedHashMap<>();

    @Setter
    @Getter
    public static class QueueDef {
        private String queue;
        private String exchange;
        private String routingKey;
        private int ttl = 60000; // default 60s

        // tên DLQ và DLX tự sinh từ tên queue
        public String getDlq() { return queue + ".dlq"; }
        public String getDlx() { return exchange + ".dlx"; }
        public String getDlqRoutingKey() { return routingKey + ".dlq"; }
    }
}
