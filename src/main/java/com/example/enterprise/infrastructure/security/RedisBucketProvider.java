package com.example.enterprise.infrastructure.security;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.StringCodec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Supplier;

@Component
@ConditionalOnProperty(name = "app.rate-limit.backend", havingValue = "redis")
@Slf4j
public class RedisBucketProvider implements BucketProvider {

    private static final int CAPACITY = 5;
    private static final Duration REFILL_PERIOD = Duration.ofMinutes(1);
    private static final Duration KEY_TTL = Duration.ofMinutes(30);

    private final ProxyManager<String> proxyManager;
    private final RedisClient redisClient;
    private final StatefulRedisConnection<String, byte[]> connection;

    public RedisBucketProvider(
            @Value("${spring.data.redis.host:localhost}") String host,
            @Value("${spring.data.redis.port:6379}") int port) {
        this.redisClient = RedisClient.create(RedisURI.create(host, port));
        this.connection = redisClient.connect(ByteArrayCodec.valueOf(StringCodec.UTF8.getCharset()));
        this.proxyManager = LettuceBasedProxyManager.builderFor(connection)
                .withExpirationStrategy(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(KEY_TTL))
                .build();
        log.info("RedisBucketProvider initialized: {}:{}", host, port);
    }

    @Override
    public Bucket resolveBucket(String key) {
        Supplier<BucketConfiguration> configSupplier = () -> BucketConfiguration.builder()
                .addLimit(limit -> limit.capacity(CAPACITY).refillGreedy(CAPACITY, REFILL_PERIOD))
                .build();

        return proxyManager.builder()
                .build("rate-limit:" + key, configSupplier);
    }
}
