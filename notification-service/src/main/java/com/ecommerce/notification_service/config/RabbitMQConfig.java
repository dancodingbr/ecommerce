package com.ecommerce.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "order.exchange";
    public static final String QUEUE = "order.placed.queue";
    public static final String ROUTING_KEY = "order.placed";

    /**
     * Creates a Direct Exchange.
     * A Direct Exchange delivers messages to queues based on an exact match
     * between the routing key in the message and the routing key in the binding.
     */
    @Bean
    public DirectExchange orderExchange() {
        return new DirectExchange(EXCHANGE);
    }

    /**
     * Creates a Queue.
     * This is the buffer that will hold the messages until they are consumed.
     */
    @Bean
    public Queue orderQueue() {
        return new Queue(QUEUE);
    }

    /**
     * Binds the Queue to the Exchange using a specific Routing Key.
     * This "glues" the infrastructure together so the exchange knows
     * where to send messages marked with "order.placed".
     */
    @Bean
    public Binding binding(Queue orderQueue, DirectExchange orderExchange) {
        return BindingBuilder.bind(orderQueue)
                .to(orderExchange)
                .with(ROUTING_KEY);
    }

    /**
     * Ensures messages are sent as readable JSON strings.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

}
