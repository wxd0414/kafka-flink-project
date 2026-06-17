package com.example.evaluatoroptimizer.interceptor;

import com.example.evaluatoroptimizer.model.ApiCallEvent;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.atomic.AtomicLong;

/**
 * API调用拦截器 - 拦截所有 /api/** 请求
 * 记录请求开始时间，在请求完成后异步发送事件到 Kafka
 *
 * 生产特性：
 * - 异步非阻塞发送，不影响主业务响应速度
 * - 发送失败回调 + 失败计数，便于监控告警
 * - 异常全部捕获，绝不干扰主业务
 */
@Component
public class ApiCallInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(ApiCallInterceptor.class);
    private static final String START_TIME_ATTR = "_api_start_time";

    private final KafkaTemplate<String, ApiCallEvent> kafkaTemplate;
    private final String topic;

    /** 发送失败计数器（可用于监控告警） */
    private final AtomicLong sendFailCount = new AtomicLong(0);
    /** 发送成功计数器 */
    private final AtomicLong sendSuccessCount = new AtomicLong(0);

    public ApiCallInterceptor(KafkaTemplate<String, ApiCallEvent> kafkaTemplate,
                              @Value("${api.stats.kafka-topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME_ATTR, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        Long startTime = (Long) request.getAttribute(START_TIME_ATTR);
        if (startTime == null) return;

        long responseTime = System.currentTimeMillis() - startTime;

        ApiCallEvent event = new ApiCallEvent(
                request.getRequestURI(),
                request.getMethod(),
                response.getStatus(),
                responseTime,
                System.currentTimeMillis()
        );

        try {
            // 异步发送 + 回调，不阻塞主业务
            kafkaTemplate.send(topic, event.getPath(), event)
                    .whenComplete((result, throwable) -> {
                        if (throwable != null) {
                            long failCount = sendFailCount.incrementAndGet();
                            log.warn("API事件发送失败 [累计失败: {}次]: {} | 原因: {}",
                                    failCount, event.getPath(), throwable.getMessage());
                        } else {
                            sendSuccessCount.incrementAndGet();
                            log.debug("API事件已发送: {}", event);
                        }
                    });
        } catch (Exception e) {
            // send() 本身抛异常（如序列化失败），也不影响主业务
            long failCount = sendFailCount.incrementAndGet();
            log.warn("API事件提交失败 [累计失败: {}次]: {}", failCount, e.getMessage());
        }
    }

    /** 获取发送失败次数（供监控/管理接口使用） */
    public long getSendFailCount() {
        return sendFailCount.get();
    }

    /** 获取发送成功次数 */
    public long getSendSuccessCount() {
        return sendSuccessCount.get();
    }
}
