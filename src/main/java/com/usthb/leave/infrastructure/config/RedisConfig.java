package com.usthb.leave.infrastructure.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.usthb.leave.query.model.LeaveRequestView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, LeaveRequestView> leaveRedisTemplate(
            RedisConnectionFactory connectionFactory) {

        RedisTemplate<String, LeaveRequestView> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );

        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new JacksonRedisSerializer<>(objectMapper, LeaveRequestView.class));
        template.setHashValueSerializer(new JacksonRedisSerializer<>(objectMapper, LeaveRequestView.class));

        template.afterPropertiesSet();
        return template;
    }

    /**
     * Generic Jackson-based Redis serializer — same implementation as the attendance service.
     */
    public static class JacksonRedisSerializer<T> implements RedisSerializer<T> {

        private final ObjectMapper objectMapper;
        private final Class<T> type;

        public JacksonRedisSerializer(ObjectMapper objectMapper, Class<T> type) {
            this.objectMapper = objectMapper;
            this.type = type;
        }

        @Override
        public byte[] serialize(T t) throws SerializationException {
            if (t == null) return new byte[0];
            try {
                return objectMapper.writeValueAsBytes(t);
            } catch (Exception e) {
                throw new SerializationException("Could not serialize: " + e.getMessage(), e);
            }
        }

        @Override
        public T deserialize(byte[] bytes) throws SerializationException {
            if (bytes == null || bytes.length == 0) return null;
            try {
                return objectMapper.readValue(bytes, type);
            } catch (Exception e) {
                throw new SerializationException("Could not deserialize: " + e.getMessage(), e);
            }
        }
    }
}