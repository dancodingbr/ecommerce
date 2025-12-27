package com.ecommerce.cart_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class RedisConfig {

    // 1. Explicitly configure the Connection Factory (Optional, allows fine-tuning)
    // If you skip this, Spring Boot does it automatically based on application.yml
    @Bean
    public RedisConnectionFactory redisConnectionFactory() {
        return new LettuceConnectionFactory();
    }

    // 2. Configure the Template (ensuring it uses the factory)
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // 1. Configure the ObjectMapper for the new Serializer
        ObjectMapper mapper = new ObjectMapper();
        // 2. Initialize the specific Jackson2JsonRedisSerializer
        JacksonJsonRedisSerializer<Object> serializer = new JacksonJsonRedisSerializer<>(mapper, Object.class);

        // Key Serializer: Standard "top-level" keys (e.g., "cart:user123")
        template.setKeySerializer(new StringRedisSerializer());
        // Value Serializer: The actual Cart object stored at that key
        template.setValueSerializer(serializer);
        // Sets the serializer for the 'fields' (keys) inside a Redis Hash
        template.setHashKeySerializer(new StringRedisSerializer());
        // Sets the serializer for the 'values' assigned to those fields inside the Hash
        template.setHashValueSerializer(serializer);

        return template;
    }
}
