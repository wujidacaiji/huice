package com.huice.study.infrastructure.redis;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.redisson.config.Config;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.io.IOException;

/**
 * Redisson 客户端配置，创建带多租户隔离的 Redis 客户端 Bean。
 */
@Slf4j // 自动生成 log 字段（private static final Logger log）
@Configuration
@ConditionalOnProperty(prefix = "spring.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedissonConfiguration {

    // @Value 从 application.yml/properties 中读取配置，注入到字段。
    // redissonConfig 是 Redisson 的 YAML 配置文件路径。
    // 参考：https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/value-annotations.html
    @Value("${spring.redis.redisson.config}")
    private String redissonConfig;

    // @Primary：当有多个 RedissonClient 类型的 Bean 时，@Autowired 默认注入此 Bean。
    // 参数 tenant=true：这是一个"租户感知"的 Redis 客户端，key 会自动加上租户 ID 前缀。
    // 参考：https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired-primary.html
    @Bean
    @Primary
    public RedissonClient tenantRedisson(InnerRedissonClient innerRedisson) {
        return new TenantRedissonClientProxy(innerRedisson.getRedisson(), true);
    }

    // @Qualifier("global")：需要"全局（非租户隔离）"Redis 时使用 @Qualifier("global") 注入。
    // 参数 tenant=false：不加租户前缀，使用 "@g:" 前缀表示全局 key。
    // 比如配置中心的全局锁，不需要区分租户。
    @Bean
    @Qualifier("global")
    public RedissonClient globalRedisson(InnerRedissonClient innerRedisson) {
        return new TenantRedissonClientProxy(innerRedisson.getRedisson(), false);
    }

    @AllArgsConstructor // 自动生成全参构造方法
    @Getter // 自动生成所有字段的 getter 方法
    public static class InnerRedissonClient {
        private RedissonClient redisson;

        public void destroy() {
            log.info("Redisson shutdown");
            redisson.shutdown();
        }
    }

    // 核心 Bean：创建实际的 Redisson 客户端实例。
    // tenantRedisson 和 globalRedisson 都包装了同一个 innerRedisson，
    // 区别在于代理层是否做 key 前缀处理。
    @Bean
    InnerRedissonClient innerRedisson() {
        Config config;
        try {
            // Config.fromYAML：从 YAML 文件加载 Redisson 配置。
            // YAML 文件可以配置 Redis 地址、密码、连接池、集群等信息。
            // 参考：https://redisson.org/docs/configuration/
            config = Config.fromYAML(redissonConfig);
        } catch (IOException e) {
            throw new IllegalArgumentException("Can't parse Redisson config", e);
        }

        // setCodec 设置序列化方式。
        // StringCodec.INSTANCE：所有 key/value 以字符串形式存储（UTF-8 编码），
        // 优点是 Redis 中看到的是可读字符串，方便运维排查。
        // 其他常用 Codec：JsonJacksonCodec（对象→JSON）、Kryo5Codec（高性能二进制）。
        config.setCodec(StringCodec.INSTANCE);
        return new InnerRedissonClient(Redisson.create(config));
    }
}