package com.example.evaluatoroptimizer.model;

import java.io.Serializable;

/**
 * API调用事件 - 每次API请求产生的事件记录
 * 用于 Kafka 消息传递和 Flink 窗口聚合
 */
public class ApiCallEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    /** API路径，如 /api/gps/add */
    private String path;
    /** HTTP方法，如 GET/POST */
    private String method;
    /** 响应状态码 */
    private int status;
    /** 请求耗时(毫秒) */
    private long responseTime;
    /** 事件时间戳 */
    private long timestamp;

    public ApiCallEvent() {}

    public ApiCallEvent(String path, String method, int status, long responseTime, long timestamp) {
        this.path = path;
        this.method = method;
        this.status = status;
        this.responseTime = responseTime;
        this.timestamp = timestamp;
    }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }

    public long getResponseTime() { return responseTime; }
    public void setResponseTime(long responseTime) { this.responseTime = responseTime; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return "ApiCallEvent{path='" + path + "', method='" + method + "', status=" + status +
                ", responseTime=" + responseTime + "ms, timestamp=" + timestamp + '}';
    }
}
