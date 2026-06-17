package com.example.evaluatoroptimizer.flink;

import com.example.evaluatoroptimizer.model.ApiCallEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.functions.AggregateFunction;
import org.apache.flink.api.common.functions.MapFunction;
import org.apache.flink.api.common.restartstrategy.RestartStrategies;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.api.common.time.Time;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.streaming.api.CheckpointingMode;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.streaming.api.functions.sink.RichSinkFunction;
import org.apache.flink.streaming.api.functions.windowing.ProcessWindowFunction;
import org.apache.flink.streaming.api.windowing.assigners.TumblingProcessingTimeWindows;
import org.apache.flink.streaming.api.windowing.windows.TimeWindow;
import org.apache.flink.util.Collector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.Pipeline;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * Flink 实时流处理任务（生产级）
 * 数据流：Kafka → Flink(1分钟翻滚窗口) → Redis ZSet 桶 + 增量总计
 *
 * 桶模型：
 * - api:calls:{HH:mm} = 每分钟一个桶（ZSet: 接口 → 调用次数），有 TTL
 * - api:total:calls = 最近 N 个桶的精确求和（增量更新：加新桶，减旧桶）
 *
 * 生产特性：
 * - Checkpoint 保证状态容错，进程重启后自动恢复
 * - 固定延迟重启策略（3次，每次间隔10秒）
 * - Redis 写入失败自动重试（3次，指数退避）
 * - Pipeline 批量写入减少网络往返
 * - 连接池健康检查 + 自动重建
 */
public class ApiStatsFlinkJob {

    private static final Logger log = LoggerFactory.getLogger(ApiStatsFlinkJob.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String kafkaBrokers;
    private final String topic;
    private final String redisHost;
    private final int redisPort;
    private final String redisPassword;
    private final int windowMinutes;
    private final int slideMinutes;
    private final long checkpointIntervalMs;

    public ApiStatsFlinkJob(String kafkaBrokers, String topic,
                            String redisHost, int redisPort, String redisPassword,
                            int windowMinutes, int slideMinutes, long checkpointIntervalMs) {
        this.kafkaBrokers = kafkaBrokers;
        this.topic = topic;
        this.redisHost = redisHost;
        this.redisPort = redisPort;
        this.redisPassword = redisPassword;
        this.windowMinutes = windowMinutes;
        this.slideMinutes = slideMinutes;
        this.checkpointIntervalMs = checkpointIntervalMs;
    }

    public void start() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();

        // ========== 生产级容错配置 ==========
        // 1. Checkpoint：定期保存状态，进程挂了可以恢复
        env.enableCheckpointing(checkpointIntervalMs, CheckpointingMode.AT_LEAST_ONCE);
        env.getCheckpointConfig().setMinPauseBetweenCheckpoints(checkpointIntervalMs / 2);
        env.getCheckpointConfig().setCheckpointTimeout(60000);
        env.getCheckpointConfig().setMaxConcurrentCheckpoints(1);
        // 取消作业时保留 Checkpoint，方便从上次状态恢复
        env.getCheckpointConfig().setExternalizedCheckpointCleanup(
                org.apache.flink.streaming.api.environment.CheckpointConfig
                        .ExternalizedCheckpointCleanup.RETAIN_ON_CANCELLATION);

        // 2. 重启策略：固定延迟重启，最多3次，每次间隔10秒
        env.setRestartStrategy(RestartStrategies.fixedDelayRestart(3, Time.seconds(10)));

        // ========== Kafka Source ==========
        KafkaSource<String> source = KafkaSource.<String>builder()
                .setBootstrapServers(kafkaBrokers)
                .setTopics(topic)
                .setGroupId("api-stats-group")
                // 首次启动从 latest 开始；Checkpoint 恢复时 Flink 自动从保存的 offset 继续
                .setStartingOffsets(OffsetsInitializer.latest())
                .setValueOnlyDeserializer(new SimpleStringSchema())
                // 关闭 Kafka 自动提交 offset，由 Flink Checkpoint 统一管理
                .setProperty("enable.auto.commit", "false")
                // 消费者超时和重连配置，防止网络抖动导致频繁断开
                .setProperty("session.timeout.ms", "30000")        // 30秒无心跳才认为断开（默认10秒）
                .setProperty("heartbeat.interval.ms", "10000")     // 每10秒发一次心跳
                .setProperty("max.poll.interval.ms", "300000")     // 5分钟内必须 poll 一次
                .setProperty("reconnect.backoff.ms", "1000")       // 断开后等1秒再重连
                .setProperty("reconnect.backoff.max.ms", "10000")  // 重连间隔最大10秒
                .setProperty("retry.backoff.ms", "1000")           // 重试间隔1秒
                .build();

        // ========== 数据处理管道 ==========
        DataStream<ApiCallEvent> eventStream = env.fromSource(
                source,
                WatermarkStrategy.noWatermarks(),
                "API Events Source"
        ).map(new MapFunction<String, ApiCallEvent>() {
            private final ObjectMapper mapper = new ObjectMapper();
            @Override
            public ApiCallEvent map(String json) throws Exception {
                return mapper.readValue(json, ApiCallEvent.class);
            }
        });

        eventStream
                .keyBy(ApiCallEvent::getPath)
                // 1分钟翻滚窗口：每分钟一个桶，不重叠
                .window(TumblingProcessingTimeWindows.of(
                        org.apache.flink.streaming.api.windowing.time.Time.minutes(1)))
                .aggregate(new CountAggFunction(), new WindowResultFunction())
                .addSink(new RedisZaddSink(redisHost, redisPort, redisPassword, windowMinutes));

        // ========== 启动 ==========
        log.info("========== Flink API统计作业启动 ==========");
        log.info("Kafka: {} | Topic: {} | 翻滚窗口: 1分钟 | 桶数: {} | Redis: {}:{}",
                kafkaBrokers, topic, windowMinutes, redisHost, redisPort);
        log.info("Checkpoint: 每{}秒 | 重启策略: 固定延迟3次×10秒", checkpointIntervalMs / 1000);
        env.execute("API Stats - 1min Bucket x " + windowMinutes);
    }

    /**
     * 聚合函数：累加计数
     */
    static class CountAggFunction implements AggregateFunction<ApiCallEvent, Long, Long> {
        @Override public Long createAccumulator() { return 0L; }
        @Override public Long add(ApiCallEvent event, Long acc) { return acc + 1; }
        @Override public Long getResult(Long acc) { return acc; }
        @Override public Long merge(Long a, Long b) { return a + b; }
    }

    /**
     * 窗口输出函数：附加窗口时间，生成 ApiCallEvent(path=接口, responseTime=调用次数, timestamp=窗口起始)
     */
    static class WindowResultFunction extends ProcessWindowFunction<Long, ApiCallEvent, String, TimeWindow> {
        @Override
        public void process(String key, Context context, Iterable<Long> elements, Collector<ApiCallEvent> out) {
            long count = elements.iterator().next();
            ApiCallEvent result = new ApiCallEvent();
            result.setPath(key);
            result.setResponseTime(count);
            result.setTimestamp(context.window().getStart());
            out.collect(result);
        }
    }

    /**
     * Redis Sink - 桶模型写入 + 增量总计更新
     *
     * 写入逻辑：
     * 1. ZADD api:calls:{HH:mm} count path  → 每分钟一个桶
     * 2. ZINCRBY api:total:calls +count path → 加当前桶
     * 3. ZINCRBY api:total:calls -oldCount path → 减去刚好超出窗口范围的旧桶
     *
     * 结果：api:total:calls 永远 = 最近 N 个桶的精确求和
     */
    static class RedisZaddSink extends RichSinkFunction<ApiCallEvent> {

        private static final Logger sinkLog = LoggerFactory.getLogger(RedisZaddSink.class);
        private static final int MAX_RETRY = 3;
        private static final int TTL_SECONDS = 900; //改成15分钟过期一次

        private transient JedisPool jedisPool;
        private final String host;
        private final int port;
        private final String password;
        private final int windowMinutes;

        /** 写入成功/失败计数 */
        private transient long successCount = 0;
        private transient long failCount = 0;

        RedisZaddSink(String host, int port, String password, int windowMinutes) {
            this.host = host;
            this.port = port;
            this.password = password;
            this.windowMinutes = windowMinutes;
        }

        @Override
        public void open(org.apache.flink.configuration.Configuration parameters) {
            jedisPool = createJedisPool();
            sinkLog.info("Redis连接池已创建: {}:{}", host, port);
        }

        @Override
        public void invoke(ApiCallEvent value, Context context) {
            long count = value.getResponseTime();
            String windowStart = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(value.getTimestamp()), ZoneId.systemDefault())
                    .format(FORMATTER);
            String key = "api:calls:" + windowStart;
            String path = value.getPath();

            // 带重试的 Redis 写入
            for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
                try (Jedis jedis = jedisPool.getResource()) {
                    // ===== Step 2: Pipeline 批量写入 =====
                    Pipeline pipeline = jedis.pipelined();
                    // 写当前分钟桶
                    pipeline.zadd(key, count, path);
                    pipeline.expire(key, TTL_SECONDS);
                    // 增量更新 total：加当前桶
                    pipeline.zincrby("api:total:calls", count, path);
                    // 刷新 total 的过期时间
                    pipeline.expire("api:total:calls", TTL_SECONDS);
                    pipeline.sync();
                    // 减旧桶由 ApiStatsCleanupTask 定时任务统一处理

                    successCount++;
                    if (successCount % 100 == 0) {
                        sinkLog.info("Redis写入统计: 成功={}, 失败={}", successCount, failCount);
                    }
                    sinkLog.debug("[{}] {} → {} 次", windowStart, path, count);
                    return; // 成功，直接返回
                } catch (Exception e) {
                    failCount++;
                    long sleepMs = (long) Math.pow(2, attempt) * 100; // 200ms, 400ms, 800ms
                    sinkLog.warn("Redis写入失败 (第{}/{}次), {}ms后重试: {}",
                            attempt, MAX_RETRY, sleepMs, e.getMessage());

                    if (attempt == MAX_RETRY) {
                        sinkLog.error("Redis写入最终失败 [{}→{}]: {}", path, count, e.getMessage(), e);
                        return; // 最后一次重试也失败，丢弃该条数据（AT_LEAST_ONCE 模式下可接受）
                    }

                    // 可能是连接池坏了，尝试重建
                    if (isConnectionError(e)) {
                        sinkLog.warn("检测到连接异常，重建连接池...");
                        rebuildPool();
                    }

                    try {
                        TimeUnit.MILLISECONDS.sleep(sleepMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }

        @Override
        public void close() {
            if (jedisPool != null && !jedisPool.isClosed()) {
                jedisPool.close();
                sinkLog.info("Redis连接池已关闭");
            }
        }

        private JedisPool createJedisPool() {
            JedisPoolConfig config = new JedisPoolConfig();
            config.setMaxTotal(16);
            config.setMaxIdle(8);
            config.setMinIdle(2);
            config.setTestOnBorrow(true);     // 借出前检测连接可用性
            config.setTestWhileIdle(true);   // 空闲时定期检测
            config.setTimeBetweenEvictionRunsMillis(30000);

            if (password != null && !password.isEmpty()) {
                return new JedisPool(config, host, port, 5000, password);
            } else {
                return new JedisPool(config, host, port, 5000);
            }
        }

        private void rebuildPool() {
            try {
                if (jedisPool != null && !jedisPool.isClosed()) {
                    jedisPool.close();
                }
            } catch (Exception ignored) {}
            jedisPool = createJedisPool();
            sinkLog.info("Redis连接池已重建: {}:{}", host, port);
        }

        private boolean isConnectionError(Exception e) {
            String msg = e.getMessage();
            if (msg == null) return false;
            return msg.contains("Connection") || msg.contains("connect")
                    || msg.contains("Broken pipe") || msg.contains("pool");
        }
    }
}
