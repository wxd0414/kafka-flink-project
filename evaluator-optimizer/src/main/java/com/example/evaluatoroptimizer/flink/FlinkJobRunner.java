package com.example.evaluatoroptimizer.flink;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Flink 作业启动器（生产级）
 * Spring Boot 启动后自动在后台线程启动 Flink 流处理任务
 *
 * 生产特性：
 * - Redis 分布式锁，多实例部署只有一个启动 Flink
 * - 守护线程运行，不阻塞主服务
 * - 优雅关闭，Spring 销毁时释放锁
 * - 通过 api.stats.enabled=true/false 控制是否启用
 */
@Component
@ConditionalOnProperty(name = "api.stats.enabled", havingValue = "true", matchIfMissing = false)
public class FlinkJobRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(FlinkJobRunner.class);
    private static final String LOCK_KEY = "flink:job:lock";
    private static final Duration LOCK_TTL = Duration.ofHours(2);

    @Value("${spring.kafka.bootstrap-servers}")
    private String kafkaBrokers;

    @Value("${api.stats.kafka-topic}")
    private String topic;

    @Value("${api.stats.redis-host}")
    private String redisHost;

    @Value("${api.stats.redis-port}")
    private int redisPort;

    @Value("${api.stats.redis-password:}")
    private String redisPassword;

    @Value("${api.stats.window-size-minutes}")
    private int windowMinutes;

    @Value("${api.stats.window-slide-minutes:1}")
    private int slideMinutes;

    @Value("${api.stats.checkpoint-interval-seconds:60}")
    private long checkpointIntervalSeconds;

    private final StringRedisTemplate redisTemplate;
    private volatile Thread flinkThread;
    private volatile boolean lockAcquired = false;

    public FlinkJobRunner(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void run(String... args) {
        // 1. 分布式锁：多实例部署只有一个能抢到锁并启动 Flink
        try {
            Boolean locked = redisTemplate.opsForValue()
                    .setIfAbsent(LOCK_KEY, getInstanceId(), LOCK_TTL);
            if (!Boolean.TRUE.equals(locked)) {
                log.info("其他实例已持有 Flink 作业锁，本实例跳过启动");
                return;
            }
            lockAcquired = true;
            log.info("Flink 分布式锁已获取，本实例负责运行 Flink 作业");
        } catch (Exception e) {
            log.warn("Redis 锁获取异常，降级为单实例模式启动: {}", e.getMessage());
            // Redis 不可用时降级：直接启动（适合单实例部署）
        }

        // 2. 清理旧统计数据（因为 latest() 不回放 Kafka，旧桶会导致 total 不准）
        try {
            redisTemplate.delete("api:total:calls");
            long deleted = 0;
            ScanOptions options = ScanOptions.scanOptions().match("api:calls:*").count(500).build();
            try (Cursor<String> cursor = redisTemplate.scan(options)) {
                while (cursor.hasNext()) {
                    redisTemplate.delete(cursor.next());
                    deleted++;
                }
            }
            log.info("已清理旧统计数据: api:total:calls + {} 个旧桶", deleted);
        } catch (Exception e) {
            log.warn("清理旧统计数据失败（不影响启动）: {}", e.getMessage());
        }

        // 3. 后台守护线程启动 Flink
        flinkThread = new Thread(() -> {
            try {
                log.info("正在启动 Flink API统计作业...");
                long checkpointMs = checkpointIntervalSeconds * 1000;
                new ApiStatsFlinkJob(kafkaBrokers, topic, redisHost, redisPort,
                        redisPassword, windowMinutes, slideMinutes, checkpointMs).start();
            } catch (Exception e) {
                log.error("Flink作业启动失败: {}", e.getMessage(), e);
                releaseLock();
            }
        }, "flink-api-stats-job");
        flinkThread.setDaemon(true);
        flinkThread.start();
        log.info("Flink作业线程已启动（后台运行）");

        // 4. 注册 JVM 关闭钩子，确保优雅释放锁
        Runtime.getRuntime().addShutdownHook(new Thread(this::releaseLock, "flink-lock-release"));
    }

    /**
     * 释放分布式锁
     */
    private void releaseLock() {
        if (!lockAcquired) return;
        try {
            redisTemplate.delete(LOCK_KEY);
            log.info("Flink 分布式锁已释放");
        } catch (Exception e) {
            log.warn("释放 Flink 锁失败（TTL={}后自动过期）: {}", LOCK_TTL, e.getMessage());
        }
        lockAcquired = false;
    }

    private String getInstanceId() {
        return ProcessHandle.current().pid() + "@" + System.currentTimeMillis();
    }
}
