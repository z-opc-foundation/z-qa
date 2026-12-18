package com.zifang.z.qa.admin.engine;

import com.zifang.util.json.JsonUtil;
import com.zifang.util.json.model.JsonObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 混沌工程规则解析与匹配的纯工具类：实验字段规整、故障参数解析、URL glob 匹配。
 *
 * <p>故障类型：
 * <ul>
 *   <li>LATENCY：延迟 delayMs 后正常发请求</li>
 *   <li>HTTP_ERROR：不发真实请求，直接伪造 status/body</li>
 *   <li>TIMEOUT：可选延迟后抛 SocketTimeoutException</li>
 *   <li>ABORT：直接抛 SocketException 断连</li>
 * </ul>
 */
public final class QaChaosSupport {

    public static final String FAULT_LATENCY = "LATENCY";
    public static final String FAULT_HTTP_ERROR = "HTTP_ERROR";
    public static final String FAULT_ABORT = "ABORT";
    public static final String FAULT_TIMEOUT = "TIMEOUT";
    public static final String ANY_METHOD = "*";
    public static final String DEFAULT_ERROR_BODY = "{\"code\":503,\"msg\":\"chaos injected\"}";

    private static final Set<String> FAULT_TYPES = new HashSet<>(
            Arrays.asList(FAULT_LATENCY, FAULT_HTTP_ERROR, FAULT_ABORT, FAULT_TIMEOUT));
    private static final Set<String> METHODS = new HashSet<>(
            Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS"));

    private QaChaosSupport() {
    }

    public static class Fault {
        public String faultType;
        public long delayMs;
        public int status;
        public String body;
    }

    public static String normalizeFaultType(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("faultType 必填");
        }
        String v = raw.trim().toUpperCase(Locale.ROOT);
        if (!FAULT_TYPES.contains(v)) {
            throw new IllegalArgumentException("faultType 仅支持 LATENCY / HTTP_ERROR / ABORT / TIMEOUT: " + raw);
        }
        return v;
    }

    public static String normalizeTargetMethod(String raw) {
        if (raw == null || raw.trim().isEmpty() || "*".equals(raw.trim()) || "ANY".equalsIgnoreCase(raw.trim())) {
            return ANY_METHOD;
        }
        String v = raw.trim().toUpperCase(Locale.ROOT);
        if (!METHODS.contains(v)) {
            throw new IllegalArgumentException("method 仅支持 * 或 HTTP 方法: " + raw);
        }
        return v;
    }

    public static String normalizeTargetPattern(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("targetPattern 必填");
        }
        return raw.trim();
    }

    public static int normalizeRate(Integer raw) {
        int v = raw == null ? 100 : raw;
        if (v < 0 || v > 100) {
            throw new IllegalArgumentException("ratePercent 需在 0..100 之间");
        }
        return v;
    }

    /**
     * 校验并规整 faultParams JSON，返回只含该故障类型相关键的标准 JSON 串。
     */
    public static String normalizeFaultParams(String faultType, String paramsJson) {
        String type = normalizeFaultType(faultType);
        Fault f = parseFaultStrict(type, paramsJson);
        Map<String, Object> out = new LinkedHashMap<>();
        if (FAULT_LATENCY.equals(type) || FAULT_TIMEOUT.equals(type)) {
            out.put("delayMs", f.delayMs);
        }
        if (FAULT_HTTP_ERROR.equals(type)) {
            out.put("status", f.status);
            out.put("body", f.body);
        }
        return JsonUtil.toJson(out);
    }

    /**
     * 宽容解析故障参数（执行期用）。未知键忽略，缺省给默认值；非法 JSON 会抛出异常由调用方兜底。
     */
    public static Fault parseFault(String faultType, String paramsJson) {
        return parseFaultStrict(normalizeFaultType(faultType), paramsJson);
    }

    private static Fault parseFaultStrict(String type, String paramsJson) {
        JsonObject obj = null;
        if (paramsJson != null && !paramsJson.trim().isEmpty()) {
            try {
                obj = JsonUtil.parseObject(paramsJson);
            } catch (Exception e) {
                throw new IllegalArgumentException("faultParams 不是合法 JSON: " + e.getMessage());
            }
        }
        Fault f = new Fault();
        f.faultType = type;
        if (FAULT_LATENCY.equals(type)) {
            f.delayMs = longVal(obj, "delayMs", 500);
            if (f.delayMs < 1 || f.delayMs > 600000) {
                throw new IllegalArgumentException("LATENCY.delayMs 需在 1..600000 之间");
            }
        } else if (FAULT_HTTP_ERROR.equals(type)) {
            f.status = (int) longVal(obj, "status", 503);
            if (f.status < 100 || f.status > 599) {
                throw new IllegalArgumentException("HTTP_ERROR.status 需在 100..599 之间");
            }
            String body = strVal(obj, "body", null);
            f.body = body == null ? DEFAULT_ERROR_BODY : body;
        } else if (FAULT_TIMEOUT.equals(type)) {
            f.delayMs = longVal(obj, "delayMs", 0);
            if (f.delayMs < 0 || f.delayMs > 600000) {
                throw new IllegalArgumentException("TIMEOUT.delayMs 需在 0..600000 之间");
            }
        }
        return f;
    }

    /**
     * 判断实验是否命中一次请求：方法匹配（* 任意）+ URL glob/子串匹配。
     * 模式支持逗号分隔多个备选；含 * 按 glob 编译，否则按忽略大小写子串包含。
     */
    public static boolean matches(String ruleMethod, String pattern, String reqMethod, String reqUrl) {
        if (pattern == null || pattern.trim().isEmpty() || reqUrl == null) {
            return false;
        }
        String m = ruleMethod == null || ruleMethod.trim().isEmpty()
                ? ANY_METHOD : ruleMethod.trim().toUpperCase(Locale.ROOT);
        if (!ANY_METHOD.equals(m) && reqMethod != null && !m.equalsIgnoreCase(reqMethod.trim())) {
            return false;
        }
        for (String raw : pattern.split(",")) {
            String p = raw.trim();
            if (p.isEmpty()) {
                continue;
            }
            if (p.contains("*")) {
                StringBuilder regex = new StringBuilder();
                String[] chunks = p.split("\\*", -1);
                for (int i = 0; i < chunks.length; i++) {
                    if (i > 0) {
                        regex.append(".*");
                    }
                    regex.append(Pattern.quote(chunks[i]));
                }
                if (Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE)
                        .matcher(reqUrl).find()) {
                    return true;
                }
            } else if (reqUrl.toLowerCase(Locale.ROOT).contains(p.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static long longVal(JsonObject obj, String key, long def) {
        Object v = obj == null ? null : obj.get(key);
        if (v == null) {
            return def;
        }
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " 需为整数: " + v);
        }
    }

    private static String strVal(JsonObject obj, String key, String def) {
        Object v = obj == null ? null : obj.get(key);
        return v == null ? def : String.valueOf(v);
    }
}
