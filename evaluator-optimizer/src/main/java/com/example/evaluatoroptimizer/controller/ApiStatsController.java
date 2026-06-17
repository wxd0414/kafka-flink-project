package com.example.evaluatoroptimizer.controller;

import com.example.evaluatoroptimizer.interceptor.ApiCallInterceptor;
import com.example.evaluatoroptimizer.service.ApiStatsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * API 统计查询接口 - 读取 Redis 中 Flink 窗口聚合结果
 *
 * 接口说明：
 *   GET /api/stats/top?window=2026-06-17 15:00&topN=10   → 某窗口期 TOP 接口排名
 *   GET /api/stats/count?window=2026-06-17 15:00&path=/api/gps/add → 某接口在窗口期的调用次数
 *   GET /api/stats/all?window=2026-06-17 15:00           → 某窗口期所有接口调用次数
 *   GET /api/stats/total?topN=10                         → 历史总计 TOP 接口排名
 *   GET /api/stats/health                                → 统计链路健康检查
 */
@RestController
@RequestMapping("/api/stats")
public class ApiStatsController {

    private static final DateTimeFormatter WINDOW_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ApiStatsService apiStatsService;
    private final ApiCallInterceptor apiCallInterceptor;

    public ApiStatsController(ApiStatsService apiStatsService,
                              ApiCallInterceptor apiCallInterceptor) {
        this.apiStatsService = apiStatsService;
        this.apiCallInterceptor = apiCallInterceptor;
    }

    /**
     * 查询指定时间窗口的 TOP API 调用排名
     * @param windowStart 窗口开始时间，格式 "yyyy-MM-dd HH:mm"
     * @param topN 返回前 N 个，默认 10，最大 100
     */
    @GetMapping("/top")
    public ResponseEntity<?> getTopApis(
            @RequestParam("window") String windowStart,
            @RequestParam(value = "topN", defaultValue = "10") int topN) {
        if (!isValidWindow(windowStart)) {
            return ResponseEntity.badRequest().body(errorBody("window 格式错误，应为 yyyy-MM-dd HH:mm"));
        }
        topN = Math.max(1, Math.min(topN, 100)); // 限制 1~100
        return ResponseEntity.ok(apiStatsService.getTopApis(windowStart, topN));
    }

    /**
     * 查询指定接口在某个时间窗口的调用次数
     */
    @GetMapping("/count")
    public ResponseEntity<?> getApiCount(
            @RequestParam("window") String windowStart,
            @RequestParam("path") String path) {
        if (!isValidWindow(windowStart)) {
            return ResponseEntity.badRequest().body(errorBody("window 格式错误，应为 yyyy-MM-dd HH:mm"));
        }
        Long count = apiStatsService.getApiCount(windowStart, path);
        return ResponseEntity.ok(Map.of("window", windowStart, "path", path, "count", count));
    }

    /**
     * 查询指定时间窗口内所有接口的调用次数
     */
    @GetMapping("/all")
    public ResponseEntity<?> getAllCounts(@RequestParam("window") String windowStart) {
        if (!isValidWindow(windowStart)) {
            return ResponseEntity.badRequest().body(errorBody("window 格式错误，应为 yyyy-MM-dd HH:mm"));
        }
        return ResponseEntity.ok(apiStatsService.getAllCounts(windowStart));
    }

    /**
     * 查询历史总计 TOP API 排名（所有窗口的累计）
     */
    @GetMapping("/total")
    public ResponseEntity<List<Map<String, Object>>> getTotalTopApis(
            @RequestParam(value = "topN", defaultValue = "10") int topN) {
        topN = Math.max(1, Math.min(topN, 100));
        return ResponseEntity.ok(apiStatsService.getTotalTopApis(topN));
    }

    /**
     * 统计链路健康检查
     * 返回 Kafka 发送成功/失败计数，便于运维监控
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "kafkaSendSuccess", apiCallInterceptor.getSendSuccessCount(),
                "kafkaSendFail", apiCallInterceptor.getSendFailCount(),
                "timestamp", System.currentTimeMillis()
        ));
    }

    private boolean isValidWindow(String window) {
        try {
            LocalDateTime.parse(window, WINDOW_FORMAT);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private Map<String, String> errorBody(String message) {
        return Map.of("error", message);
    }
}
