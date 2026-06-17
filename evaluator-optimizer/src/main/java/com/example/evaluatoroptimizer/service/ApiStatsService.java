package com.example.evaluatoroptimizer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * API 统计服务 - 从 Redis 读取 Flink 窗口聚合结果
 *
 * 生产特性：
 * - Redis 操作异常捕获，不会导致 500 错误
 * - 空结果统一返回空集合/0，前端无需判空
 * - getTotalTopApis 直接读 api:total:calls（最近 N 个桶的精确求和，由 Flink 增量维护）
 */
@Service
public class ApiStatsService {

    private static final Logger log = LoggerFactory.getLogger(ApiStatsService.class);
    private static final String KEY_PREFIX = "api:calls:";
    private static final String TOTAL_KEY = "api:total:calls";

    private final StringRedisTemplate redisTemplate;

    public ApiStatsService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 获取指定时间窗口的 TOP API 调用排名
     * @param windowStart 窗口开始时间，格式 "yyyy-MM-dd HH:mm"
     */
    public List<Map<String, Object>> getTopApis(String windowStart, int topN) {
        String key = KEY_PREFIX + windowStart;
        try {
            Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet()
                    .reverseRangeWithScores(key, 0, topN - 1L);
            if (tuples == null || tuples.isEmpty()) return Collections.emptyList();

            List<Map<String, Object>> result = new ArrayList<>();
            int rank = 1;
            for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("rank", rank++);
                item.put("path", tuple.getValue());
                item.put("count", tuple.getScore() != null ? tuple.getScore().longValue() : 0);
                result.add(item);
            }
            return result;
        } catch (Exception e) {
            log.error("查询TopApis失败 [window={}]: {}", windowStart, e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * 获取指定时间窗口内某个接口的调用次数
     */
    public Long getApiCount(String windowStart, String path) {
        String key = KEY_PREFIX + windowStart;
        try {
            Double score = redisTemplate.opsForZSet().score(key, path);
            return score != null ? score.longValue() : 0L;
        } catch (Exception e) {
            log.error("查询ApiCount失败 [window={}, path={}]: {}", windowStart, path, e.getMessage(), e);
            return 0L;
        }
    }

    /**
     * 获取指定时间窗口内所有接口的调用次数
     */
    public Map<String, String> getAllCounts(String windowStart) {
        String key = KEY_PREFIX + windowStart;
        try {
            Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet()
                    .rangeWithScores(key, 0, -1);
            Map<String, String> result = new LinkedHashMap<>();
            if (tuples != null) {
                for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                    result.put(tuple.getValue(),
                            String.valueOf(tuple.getScore() != null ? tuple.getScore().longValue() : 0));
                }
            }
            return result;
        } catch (Exception e) {
            log.error("查询AllCounts失败 [window={}]: {}", windowStart, e.getMessage(), e);
            return Collections.emptyMap();
        }
    }

    /**
     * 获取总计 TOP API 排名
     * 直接读 api:total:calls（Flink 每分钟增量更新：加新桶 - 减旧桶 = 最近 N 个桶的精确求和）
     */
    public List<Map<String, Object>> getTotalTopApis(int topN) {
        try {
            Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet()
                    .reverseRangeWithScores(TOTAL_KEY, 0, topN - 1L);
            if (tuples == null || tuples.isEmpty()) return Collections.emptyList();

            List<Map<String, Object>> result = new ArrayList<>();
            int rank = 1;
            for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("rank", rank++);
                item.put("path", tuple.getValue());
                item.put("count", tuple.getScore() != null ? tuple.getScore().longValue() : 0);
                result.add(item);
            }
            return result;
        } catch (Exception e) {
            log.error("查询TotalTopApis失败: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }
}
