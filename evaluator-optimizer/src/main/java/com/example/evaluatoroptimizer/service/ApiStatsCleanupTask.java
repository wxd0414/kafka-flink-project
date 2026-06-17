package com.example.evaluatoroptimizer.service;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;

/**
 * API 统计定时清理任务
 *
 * 职责：每分钟减去超出窗口范围的旧桶，维护 api:total:calls 的准确性
 *
 * 设计：
 * - Flink Sink 只做"加"（写桶 + 加 total）
 * - 本定时任务全权负责"减"（减旧桶 + 清理零分成员）
 * - 职责分离，无冲突
 */

@Component
@EnableScheduling
@ConditionalOnProperty(name = "api.stats.enabled", havingValue = "true", matchIfMissing = false)
public class ApiStatsCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(ApiStatsCleanupTask.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String BUCKET_PREFIX = "api:calls:";
    private static final String TOTAL_KEY = "api:total:calls";

    private final StringRedisTemplate redisTemplate;
    private final int windowMinutes;

    public ApiStatsCleanupTask(
            StringRedisTemplate redisTemplate,
            @Value("${api.stats.window-size-minutes:10}") int windowMinutes) {
        this.redisTemplate = redisTemplate;
        this.windowMinutes = windowMinutes;
    }

    /**
     * 每分钟执行一次：减去刚好超出窗口的旧桶
     *
     * 例如 windowMinutes=10，当前时间 17:15：
     * - 有效窗口：17:05 - 17:14（10个桶）
     * - 需要减去：17:04 的桶（刚刚超出窗口）
     */
    @Scheduled(cron = "0 * * * * ?")
    public void cleanupExpiredBuckets() {
        log.info("开始执行定时清理任务 {}", LocalDateTime.now().format(FORMATTER));
        try {
            LocalDateTime now = LocalDateTime.now();
            // 需要减去的时间 = 当前时间 - windowMinutes - 1
            // 例如现在 17:15，windowMinutes=10，减去 17:04 的桶
            LocalDateTime expiredTime = now.minusMinutes(windowMinutes + 1);
            String expiredKey = BUCKET_PREFIX + expiredTime.format(FORMATTER);

            // 读取旧桶的所有成员
            Set<ZSetOperations.TypedTuple<String>> members = redisTemplate.opsForZSet()
                    .rangeWithScores(expiredKey, 0, -1);

            if (members == null || members.isEmpty()) {
                return; // 旧桶不存在或为空
            }

            // 逐个减去旧桶的数据
            int cleaned = 0;
            for (ZSetOperations.TypedTuple<String> tuple : members) {
                String path = tuple.getValue();
                Double score = tuple.getScore();
                if (path != null && score != null && score > 0) {
                    redisTemplate.opsForZSet().incrementScore(TOTAL_KEY, path, -score);
                    cleaned++;
                }
            }

            if (cleaned > 0) {
                log.info("已减去过期桶 [{}]，更新 {} 个接口", expiredKey, cleaned);
            }

            // 清理 total 中 score <= 0 的成员
            cleanupZeroScores();

        } catch (Exception e) {
            log.warn("定时清理失败: {}", e.getMessage());
        }
    }

    /**
     * 清理 total 中 score <= 0 的成员
     */
    private void cleanupZeroScores() {
        try {
            Set<String> zeroMembers = redisTemplate.opsForZSet()
                    .rangeByScore(TOTAL_KEY, Double.NEGATIVE_INFINITY, 0);

            if (zeroMembers != null && !zeroMembers.isEmpty()) {
                redisTemplate.opsForZSet().remove(TOTAL_KEY, zeroMembers.toArray());
                log.debug("清理 {} 个归零接口", zeroMembers.size());
            }
        } catch (Exception e) {
            log.debug("清理零分成员失败: {}", e.getMessage());
        }
    }
}
