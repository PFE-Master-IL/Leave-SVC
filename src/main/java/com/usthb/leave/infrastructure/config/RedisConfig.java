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
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    /**
     * Typed template for single LeaveRequestView records (used by LeaveCacheService
     * via LeaveRequestReadRepository / Spring Data Redis).
     */
    @Bean
    public RedisTemplate<String, LeaveRequestView> leaveRedisTemplate(
            RedisConnectionFactory connectionFactory) {

        RedisTemplate<String, LeaveRequestView> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        ObjectMapper objectMapper = buildObjectMapper();

        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new JacksonRedisSerializer<>(objectMapper, LeaveRequestView.class));
        template.setHashValueSerializer(new JacksonRedisSerializer<>(objectMapper, LeaveRequestView.class));

        template.afterPropertiesSet();
        return template;
    }

    /**
     * FIX: Generic Object template used by LeaveCacheService to store List<LeaveRequestView>
     * and List<LeaveBalanceView> in Redis.
     *
     * GenericJackson2JsonRedisSerializer writes the full class name as @class so
     * deserialization can reconstruct the correct type (including List<T>).
     *
     * Named "cacheRedisTemplate" to match the field name in LeaveCacheService.
     */
    @Bean
    public RedisTemplate<String, Object> cacheRedisTemplate(
            RedisConnectionFactory connectionFactory) {

        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        ObjectMapper objectMapper = buildObjectMapper();
        GenericJackson2JsonRedisSerializer serializer =
                new GenericJackson2JsonRedisSerializer(objectMapper);

        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(serializer);
        template.setHashValueSerializer(serializer);

        template.afterPropertiesSet();
        return template;
    }

    private ObjectMapper buildObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );
        return objectMapper;
    }

    /**
     * Generic Jackson-based Redis serializer for typed values.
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