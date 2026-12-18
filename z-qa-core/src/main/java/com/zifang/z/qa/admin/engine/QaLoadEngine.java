package com.zifang.z.qa.admin.engine;

import com.zifang.util.json.JsonUtil;
import com.zifang.util.json.model.JsonObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;

/**
 * 轻量压测引擎：固定并发线程 + 持续时间窗口，基于 JDK HttpURLConnection 发真实请求。
 *
 * <p>统计口径：延迟包含连接+响应读取；成功判定 = expectedStatus 命中，未指定时 2xx；
 * 分位数用最近秩法（nearest-rank）。引擎本身无 Spring 依赖，便于单测与复用。
 */
public final class QaLoadEngine {

    private static final int MAX_ERROR_SAMPLES = 20;

    private QaLoadEngine() {
    }

    public static class LoadSpec {
        public String url;
        public String method = "GET";
        public String headersJson;
        public String body;
        public int concurrency = 10;
        public int durationSec = 10;
        public int rampSec = 0;
        public int timeoutMs = 5000;
        public Integer expectedStatus;
    }

    public static class LoadStats {
        public long totalRequests;
        public long successRequests;
        public long failedRequests;
        public double errorRate;
        public long elapsedMs;
        public double avgMs;
        public long minMs;
        public long maxMs;
        public long p50Ms;
        public long p95Ms;
        public long p99Ms;
        public double qps;
        public Map<Integer, Long> statusCounts = new LinkedHashMap<>();
        public List<String> errorSamples = new ArrayList<>();
    }

    public static LoadStats run(LoadSpec spec, BooleanSupplier aborted) {
        int concurrency = Math.max(1, spec.concurrency);
        long durationMs = Math.max(1, spec.durationSec) * 1000L;
        long rampMs = Math.max(0, spec.rampSec) * 1000L;
        int timeoutMs = Math.max(100, spec.timeoutMs);
        String method = spec.method == null || spec.method.trim().isEmpty()
                ? "GET" : spec.method.trim().toUpperCase(Locale.ROOT);
        Map<String, String> headers = parseHeaders(spec.headersJson);

        AtomicLong total = new AtomicLong();
        AtomicLong success = new AtomicLong();
        AtomicLong failed = new AtomicLong();
        ConcurrentLinkedQueue<Long> latencies = new ConcurrentLinkedQueue<>();
        ConcurrentHashMap<Integer, AtomicLong> statusCounts = new ConcurrentHashMap<>();
        List<String> errorSamples = Collections.synchronizedList(new ArrayList<>());

        AtomicInteger threadSeq = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(concurrency, r -> {
            Thread t = new Thread(r, "qa-load-" + threadSeq.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
        CountDownLatch go = new CountDownLatch(1);
        AtomicLong startRef = new AtomicLong();

        for (int i = 0; i < concurrency; i++) {
            final int index = i;
            pool.submit(() -> {
                try {
                    go.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                long start = startRef.get();
                long deadline = start + durationMs;
                if (rampMs > 0) {
                    long delay = rampMs * index / concurrency;
                    sleepQuietly(delay);
                }
                while (System.currentTimeMillis() < deadline
                        && (aborted == null || !aborted.getAsBoolean())
                        && !Thread.currentThread().isInterrupted()) {
                    long reqStart = System.currentTimeMillis();
                    total.incrementAndGet();
                    HttpURLConnection conn = null;
                    try {
                        conn = (HttpURLConnection) new URL(spec.url).openConnection();
                        conn.setRequestMethod(method);
                        conn.setConnectTimeout(timeoutMs);
                        conn.setReadTimeout(timeoutMs);
                        conn.setInstanceFollowRedirects(false);
                        conn.setDoInput(true);
                        for (Map.Entry<String, String> h : headers.entrySet()) {
                            conn.setRequestProperty(h.getKey(), h.getValue());
                        }
                        if (spec.body != null && !spec.body.isEmpty() && !"GET".equals(method)) {
                            conn.setDoOutput(true);
                            try (OutputStream os = conn.getOutputStream()) {
                                os.write(spec.body.getBytes(StandardCharsets.UTF_8));
                            }
                        }
                        int status = conn.getResponseCode();
                        readFully(conn, status);
                        long cost = System.currentTimeMillis() - reqStart;
                        latencies.add(cost);
                        statusCounts.computeIfAbsent(status, k -> new AtomicLong()).incrementAndGet();
                        boolean ok = spec.expectedStatus != null
                                ? status == spec.expectedStatus
                                : (status >= 200 && status < 300);
                        if (ok) {
                            success.incrementAndGet();
                        } else {
                            failed.incrementAndGet();
                            addSample(errorSamples, method + " " + spec.url + " -> HTTP " + status);
                        }
                    } catch (Exception e) {
                        long cost = System.currentTimeMillis() - reqStart;
                        latencies.add(cost);
                        failed.incrementAndGet();
                        addSample(errorSamples, method + " " + spec.url + " -> "
                                + e.getClass().getSimpleName() + ": " + e.getMessage());
                    } finally {
                        if (conn != null) {
                            conn.disconnect();
                        }
                    }
                }
            });
        }
        startRef.set(System.currentTimeMillis());
        go.countDown();

        long startMs = System.currentTimeMillis();
        pool.shutdown();
        try {
            long maxWait = rampMs + durationMs + timeoutMs + 2000L;
            if (!pool.awaitTermination(maxWait, TimeUnit.MILLISECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        if (aborted != null && aborted.getAsBoolean()) {
            pool.shutdownNow();
        }
        long elapsed = Math.max(1L, System.currentTimeMillis() - startMs);
        return buildStats(total.get(), success.get(), failed.get(), elapsed,
                latencies, statusCounts, errorSamples);
    }

    private static LoadStats buildStats(long total, long success, long failed, long elapsedMs,
                                        ConcurrentLinkedQueue<Long> latencyQueue,
                                        ConcurrentHashMap<Integer, AtomicLong> statusMap,
                                        List<String> errorSamples) {
        LoadStats stats = new LoadStats();
        stats.totalRequests = total;
        stats.successRequests = success;
        stats.failedRequests = failed;
        stats.elapsedMs = elapsedMs;
        stats.errorRate = total == 0 ? 0 : round2(failed * 100.0 / total);
        stats.qps = round2(total * 1000.0 / elapsedMs);

        List<Long> sorted = new ArrayList<>(latencyQueue);
        Collections.sort(sorted);
        long[] lat = new long[sorted.size()];
        for (int i = 0; i < lat.length; i++) {
            lat[i] = sorted.get(i);
        }
        if (lat.length == 0) {
            stats.avgMs = 0;
            stats.minMs = 0;
            stats.maxMs = 0;
            stats.p50Ms = 0;
            stats.p95Ms = 0;
            stats.p99Ms = 0;
        } else {
            long sum = 0;
            for (long v : lat) {
                sum += v;
            }
            stats.avgMs = round2(sum * 1.0 / lat.length);
            stats.minMs = lat[0];
            stats.maxMs = lat[lat.length - 1];
            stats.p50Ms = percentile(lat, 50);
            stats.p95Ms = percentile(lat, 95);
            stats.p99Ms = percentile(lat, 99);
        }

        statusMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> stats.statusCounts.put(e.getKey(), e.getValue().get()));
        synchronized (errorSamples) {
            stats.errorSamples.addAll(errorSamples);
        }
        return stats;
    }

    static long percentile(long[] sortedAsc, double p) {
        if (sortedAsc.length == 0) {
            return 0;
        }
        int rank = (int) Math.ceil(p / 100.0 * sortedAsc.length);
        int idx = Math.max(0, Math.min(sortedAsc.length - 1, rank - 1));
        return sortedAsc[idx];
    }

    private static void readFully(HttpURLConnection conn, int status) {
        try {
            InputStream is = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (is == null) {
                return;
            }
            byte[] buf = new byte[4096];
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            int n;
            while ((n = is.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            is.close();
        } catch (Exception ignored) {
        }
    }

    private static Map<String, String> parseHeaders(String json) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (json == null || json.trim().isEmpty()) {
            return headers;
        }
        JsonObject obj = JsonUtil.parseObject(json);
        for (Map.Entry<String, Object> e : obj.getAllKeyValue()) {
            headers.put(e.getKey(), e.getValue() == null ? "" : String.valueOf(e.getValue()));
        }
        return headers;
    }

    private static void addSample(List<String> samples, String sample) {
        synchronized (samples) {
            if (samples.size() < MAX_ERROR_SAMPLES) {
                samples.add(truncate(sample, 300));
            }
        }
    }

    private static String truncate(String s, int max) {
        if (s == null || s.length() <= max) {
            return s;
        }
        return s.substring(0, max) + "...";
    }

    private static void sleepQuietly(long ms) {
        if (ms <= 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
