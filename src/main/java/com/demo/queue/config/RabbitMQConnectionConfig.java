package com.demo.queue.config;

import com.rabbitmq.client.ConnectionFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class RabbitMQConnectionConfig {

    @Value("${spring.rabbitmq.host}")
    private String host;

    @Value("${spring.rabbitmq.port}")
    private int port;

    @Value("${spring.rabbitmq.username}")
    private String username;

    @Value("${spring.rabbitmq.password}")
    private String password;

    @Bean
    @Primary
    public CachingConnectionFactory connectionFactory() {
        ConnectionFactory cf = new ConnectionFactory();
        cf.setHost(host);
        cf.setPort(port);
        cf.setUsername(username);
        cf.setPassword(password);
        // Tự reconnect khi mất kết nối
        cf.setAutomaticRecoveryEnabled(true);
        cf.setNetworkRecoveryInterval(5000); // thử lại mỗi 5s
        cf.setConnectionTimeout(5000);

        CachingConnectionFactory factory = new CachingConnectionFactory(cf);
        factory.setChannelCacheSize(10);
        return factory;
    }
}
