package com.zifang.z.qa.admin.engine;

import com.zifang.util.json.JsonUtil;
import com.zifang.util.json.model.JsonArray;
import com.zifang.util.json.model.JsonObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * LLM 评测引擎（011 ⑦）：OpenAI 兼容 /v1/chat/completions 调用 + 确定性判定。
 *
 * <p>调用口径：POST JSON {@code {"model": "...", "messages": [{"role":"user","content":"<rendered>"}]}}，
 * 从 {@code choices[0].message.content} 取模型输出、从 {@code usage.total_tokens} 取 token 数。
 * 判定口径：EXACT / CONTAINS / NOT_CONTAINS / REGEX，全部确定性，不依赖 LLM-as-judge。
 * 引擎本身无 Spring 依赖，便于单测与复用。</p>
 */
public final class QaEvalEngine {

    public static final String JUDGE_EXACT = "EXACT";
    public static final String JUDGE_CONTAINS = "CONTAINS";
    public static final String JUDGE_NOT_CONTAINS = "NOT_CONTAINS";
    public static final String JUDGE_REGEX = "REGEX";

    private static final Set<String> JUDGE_TYPES = new HashSet<>(
            Arrays.asList(JUDGE_EXACT, JUDGE_CONTAINS, JUDGE_NOT_CONTAINS, JUDGE_REGEX));

    private static final String INPUT_PLACEHOLDER = "{{input}}";
    private static final String INPUT_PLACEHOLDER_ALT = "${input}";
    private static final int DETAIL_ACTUAL_MAX = 500;

    private QaEvalEngine() {
    }

    public static class ChatSpec {
        public String targetUrl;
        public String model;
        public String headersJson;
        public String promptTemplate;
        public int timeoutMs = 30000;
    }

    public static class ChatResponse {
        public boolean ok;
        public int httpStatus;
        public String content;
        public long latencyMs;
        public long tokens;
        public String error;
    }

    public static class JudgeResult {
        public boolean passed;
        public double score;
        public String detail;
    }

    public static String normalizeJudgeType(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return JUDGE_CONTAINS;
        }
        String v = raw.trim().toUpperCase(Locale.ROOT);
        if (!JUDGE_TYPES.contains(v)) {
            throw new IllegalArgumentException("judgeType 仅支持 EXACT / CONTAINS / NOT_CONTAINS / REGEX: " + raw);
        }
        return v;
    }

    /** 把用例输入渲染进 prompt 模板；模板为空直接返回输入，模板无占位符则原样返回模板。 */
    public static String renderPrompt(String template, String input) {
        String in = input == null ? "" : input;
        if (template == null || template.trim().isEmpty()) {
            return in;
        }
        if (template.contains(INPUT_PLACEHOLDER)) {
            return template.replace(INPUT_PLACEHOLDER, in);
        }
        if (template.contains(INPUT_PLACEHOLDER_ALT)) {
            return template.replace(INPUT_PLACEHOLDER_ALT, in);
        }
        return template;
    }

    /** 调一次 OpenAI 兼容对话接口并取模型输出。任何异常都落进 {@code ChatResponse.error}，不抛出。 */
    public static ChatResponse chat(ChatSpec spec, String input) {
        ChatResponse resp = new ChatResponse();
        long t0 = System.currentTimeMillis();
        HttpURLConnection conn = null;
        try {
            String url = spec.targetUrl == null ? "" : spec.targetUrl.trim();
            if (url.isEmpty()) {
                resp.error = "targetUrl 为空";
                return resp;
            }
            String rendered = renderPrompt(spec.promptTemplate, input);
            JsonObject payload = new JsonObject();
            if (spec.model != null && !spec.model.trim().isEmpty()) {
                payload.put("model", spec.model.trim());
            }
            JsonArray messages = new JsonArray();
            JsonObject msg = new JsonObject();
            msg.put("role", "user");
            msg.put("content", rendered);
            messages.add(msg);
            payload.put("messages", messages);
            byte[] bodyBytes = JsonUtil.toJson(payload).getBytes(StandardCharsets.UTF_8);

            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(spec.timeoutMs);
            conn.setReadTimeout(spec.timeoutMs);
            conn.setInstanceFollowRedirects(false);
            conn.setDoOutput(true);
            conn.setDoInput(true);
            for (Map.Entry<String, String> h : parseHeaders(spec.headersJson).entrySet()) {
                conn.setRequestProperty(h.getKey(), h.getValue());
            }
            if (!containsHeader(conn, "Content-Type")) {
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            }
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bodyBytes);
            }
            int status = conn.getResponseCode();
            resp.httpStatus = status;
            String raw = readBody(conn);
            if (status < 200 || status >= 300) {
                resp.error = "HTTP " + status + ": " + truncate(raw, 300);
                return resp;
            }
            JsonObject root = JsonUtil.parseObject(raw);
            Object choicesRaw = root.get("choices");
            JsonArray choices = choicesRaw instanceof JsonArray ? (JsonArray) choicesRaw : null;
            if (choices == null || choices.size() == 0) {
                resp.error = "响应缺少 choices: " + truncate(raw, 300);
                return resp;
            }
            JsonObject first = choices.getJsonObject(0);
            Object msgRaw = first.get("message");
            String content = msgRaw instanceof JsonObject ? ((JsonObject) msgRaw).getString("content") : null;
            resp.content = content == null ? "" : content;
            resp.tokens = extractTokens(root);
            resp.ok = true;
        } catch (Exception e) {
            resp.error = e.getClass().getSimpleName() + ": " + e.getMessage();
        } finally {
            resp.latencyMs = Math.max(0L, System.currentTimeMillis() - t0);
            if (conn != null) {
                conn.disconnect();
            }
        }
        return resp;
    }

    /**
     * 确定性判定。{@code judgeConfig} 为可选 JSON 对象：
     * CONTAINS / NOT_CONTAINS 可用 {@code keywords}（或 {@code forbidden}）数组；
     * REGEX 可用 {@code pattern}（缺省取 expectedOutput）。
     */
    public static JudgeResult judge(String judgeType, String judgeConfig, String expectedOutput, String actualOutput) {
        JudgeResult r = new JudgeResult();
        String type = normalizeJudgeType(judgeType);
        String expected = expectedOutput == null ? "" : expectedOutput;
        String actual = actualOutput == null ? "" : actualOutput;
        JsonObject config = parseConfig(judgeConfig);
        String reason;
        if (JUDGE_EXACT.equals(type)) {
            r.passed = actual.trim().equals(expected.trim());
            reason = r.passed ? "trim 后完全相等" : "trim 后不相等";
        } else if (JUDGE_CONTAINS.equals(type)) {
            List<String> keywords = keywordsOf(config, expected, "keywords", ",");
            if (keywords.isEmpty()) {
                r.passed = false;
                reason = "缺少判定关键词（expectedOutput 或 judgeConfig.keywords）";
            } else {
                List<String> missing = new ArrayList<>();
                for (String kw : keywords) {
                    if (!actual.contains(kw)) {
                        missing.add(kw);
                    }
                }
                r.passed = missing.isEmpty();
                reason = r.passed ? "关键词全部命中" : "未命中关键词: " + missing;
            }
        } else if (JUDGE_NOT_CONTAINS.equals(type)) {
            List<String> forbidden = keywordsOf(config, expected, "forbidden", ",");
            if (forbidden.isEmpty()) {
                forbidden = keywordsOf(config, expected, "keywords", ",");
            }
            List<String> hit = new ArrayList<>();
            for (String kw : forbidden) {
                if (actual.contains(kw)) {
                    hit.add(kw);
                }
            }
            r.passed = hit.isEmpty();
            reason = r.passed ? "未命中任何禁用词" : "命中禁用词: " + hit;
        } else {
            String pattern = config == null ? null : config.getString("pattern");
            if (pattern == null || pattern.trim().isEmpty()) {
                pattern = expected;
            }
            if (pattern.trim().isEmpty()) {
                r.passed = false;
                reason = "缺少正则 pattern";
            } else {
                try {
                    r.passed = Pattern.compile(pattern).matcher(actual).find();
                    reason = r.passed ? "正则命中" : "正则未命中";
                } catch (Exception e) {
                    r.passed = false;
                    reason = "正则非法: " + e.getMessage();
                }
            }
        }
        r.score = r.passed ? 1.0 : 0.0;
        JsonObject detail = new JsonObject();
        detail.put("judgeType", type);
        detail.put("passed", r.passed);
        detail.put("reason", reason);
        detail.put("expected", truncate(expected, DETAIL_ACTUAL_MAX));
        detail.put("actual", truncate(actual, DETAIL_ACTUAL_MAX));
        r.detail = JsonUtil.toJson(detail);
        return r;
    }

    private static List<String> keywordsOf(JsonObject config, String expected, String key, String fallbackSep) {
        List<String> out = new ArrayList<>();
        if (config != null) {
            Object v = config.get(key);
            if (v instanceof JsonArray) {
                JsonArray arr = (JsonArray) v;
                for (int i = 0; i < arr.size(); i++) {
                    Object item = arr.get(i);
                    if (item != null && !String.valueOf(item).trim().isEmpty()) {
                        out.add(String.valueOf(item).trim());
                    }
                }
            } else if (v instanceof String && !((String) v).trim().isEmpty()) {
                for (String s : ((String) v).split(fallbackSep)) {
                    if (!s.trim().isEmpty()) {
                        out.add(s.trim());
                    }
                }
            }
        }
        if (out.isEmpty() && expected != null && !expected.trim().isEmpty()) {
            for (String s : expected.split("\\s*[|,，]\\s*")) {
                if (!s.trim().isEmpty()) {
                    out.add(s.trim());
                }
            }
        }
        return out;
    }

    private static JsonObject parseConfig(String judgeConfig) {
        if (judgeConfig == null || judgeConfig.trim().isEmpty()) {
            return null;
        }
        try {
            return JsonUtil.parseObject(judgeConfig);
        } catch (Exception e) {
            return null;
        }
    }

    private static long extractTokens(JsonObject root) {
        try {
            Object usage = root.get("usage");
            if (usage instanceof JsonObject) {
                Long total = ((JsonObject) usage).getLong("total_tokens");
                if (total != null) {
                    return total;
                }
                Long alt = ((JsonObject) usage).getLong("totalTokens");
                if (alt != null) {
                    return alt;
                }
            }
        } catch (Exception ignored) {
        }
        return 0L;
    }

    private static Map<String, String> parseHeaders(String json) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (json == null || json.trim().isEmpty()) {
            return headers;
        }
        try {
            JsonObject obj = JsonUtil.parseObject(json);
            for (Map.Entry<String, Object> e : obj.getAllKeyValue()) {
                headers.put(e.getKey(), e.getValue() == null ? "" : String.valueOf(e.getValue()));
            }
        } catch (Exception ignored) {
        }
        return headers;
    }

    private static boolean containsHeader(HttpURLConnection conn, String name) {
        for (Map.Entry<String, java.util.List<String>> e : conn.getRequestProperties().entrySet()) {
            if (name.equalsIgnoreCase(e.getKey())) {
                return true;
            }
        }
        return false;
    }

    private static String readBody(HttpURLConnection conn) {
        try {
            InputStream is = conn.getResponseCode() >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (is == null) {
                return "";
            }
            byte[] buf = new byte[8192];
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            int n;
            while ((n = is.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            is.close();
            return baos.toString("UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private static String truncate(String s, int max) {
        if (s == null || s.length() <= max) {
            return s;
        }
        return s.substring(0, max) + "...";
    }
}
