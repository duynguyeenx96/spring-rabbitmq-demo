package com.demo.queue.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.config.StatelessRetryOperationsInterceptor;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class RabbitMQConfig {

    private final QueueProperties props;

    public RabbitMQConfig(QueueProperties props) {
        this.props = props;
    }

    // Tự động tạo Queue + Exchange + Binding cho mọi entry trong app.queues.*
    @Bean
    public Declarables queueDeclarables() {
        List<Declarable> declarables = new ArrayList<>();

        props.getQueues().forEach((name, def) -> {
            // Dead Letter Exchange & Queue
            DirectExchange dlx = new DirectExchange(def.getDlx());
            Queue dlq = QueueBuilder.durable(def.getDlq()).build();
            Binding dlqBinding = BindingBuilder.bind(dlq).to(dlx).with(def.getDlqRoutingKey());

            // Main Queue trỏ DLX khi message lỗi
            Queue queue = QueueBuilder.durable(def.getQueue())
                    .withArgument("x-dead-letter-exchange", def.getDlx())
                    .withArgument("x-dead-letter-routing-key", def.getDlqRoutingKey())
                    .withArgument("x-message-ttl", def.getTtl())
                    .build();

            DirectExchange exchange = new DirectExchange(def.getExchange());
            Binding binding = BindingBuilder.bind(queue).to(exchange).with(def.getRoutingKey());

            declarables.addAll(List.of(dlx, dlq, dlqBinding, queue, exchange, binding));
        });

        return new Declarables(declarables);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }

    // Sau khi max-attempts bị exhaust → reject không requeue → message vào DLQ
    @Bean
    public StatelessRetryOperationsInterceptor retryInterceptor() {
        return RetryInterceptorBuilder.stateless()
                .maxRetries(4) // 4 retries = 5 lần xử lý tổng cộng (như maxAttempts(5) cũ)
                .backOffOptions(3000, 2.0, 30000)
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        factory.setConcurrentConsumers(2);
        factory.setMaxConcurrentConsumers(5);
        factory.setPrefetchCount(10);
        factory.setAdviceChain(retryInterceptor());
        return factory;
    }
}
