package com.ecommerce.product.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    // 交换机名、队列名、路由键
    public static final String STOCK_EXCHANGE = "stock.exchange";
    public static final String STOCK_QUEUE = "stock.queue";
    public static final String STOCK_ROUTING_KEY = "stock.deduct";

    // 创建队列（开启持久化）
    @Bean
    public Queue stockQueue() {
        return new Queue(STOCK_QUEUE, true);
    }

    // 创建直连交换机
    @Bean
    public DirectExchange stockExchange() {
        return new DirectExchange(STOCK_EXCHANGE);
    }

    // 绑定队列到交换机
    @Bean
    public Binding stockBinding() {
        return BindingBuilder.bind(stockQueue()).to(stockExchange()).with(STOCK_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
