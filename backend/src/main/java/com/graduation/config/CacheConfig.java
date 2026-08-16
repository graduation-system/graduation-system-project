package com.graduation.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

    private final ObjectMapper redisObjectMapper;

    public CacheConfig() {
        this.redisObjectMapper = createRedisObjectMapper();
    }

    private ObjectMapper createRedisObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        // 序列化时写入类型信息，反序列化时能正确还原为实体类而非 LinkedHashMap
        mapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL, // 【修改点1】将 NON_NULL 改为 NON_FINAL，避免 null 值反序列化失败
                JsonTypeInfo.As.PROPERTY);
        return mapper;
    }

    /**
     * 统一 RedisCacheManager，按缓存名定制过期时间
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory factory) {
        GenericJackson2JsonRedisSerializer serializer = new GenericJackson2JsonRedisSerializer(redisObjectMapper);

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(5))
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer))
                .disableCachingNullValues();

        return RedisCacheManager.builder(factory)
                .cacheDefaults(defaultConfig)
                .withCacheConfiguration("organizations", defaultConfig.entryTtl(Duration.ofMinutes(30)))
                .withCacheConfiguration("availableTopics", defaultConfig.entryTtl(Duration.ofMinutes(3)))
                .withCacheConfiguration("myPhase", defaultConfig.entryTtl(Duration.ofMinutes(1)))
                .withCacheConfiguration("mySelections", defaultConfig.entryTtl(Duration.ofMinutes(3)))
                .withCacheConfiguration("candidates", defaultConfig.entryTtl(Duration.ofMinutes(3)))
                .withCacheConfiguration("userList", defaultConfig.entryTtl(Duration.ofMinutes(10)))
                .withCacheConfiguration("timeNode", defaultConfig.entryTtl(Duration.ofSeconds(30)))
                .withCacheConfiguration("studentDashboard", defaultConfig.entryTtl(Duration.ofMinutes(2)))
                .build();
    }
}
