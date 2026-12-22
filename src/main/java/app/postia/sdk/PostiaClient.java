package app.postia.sdk;

import app.postia.sdk.PostiaException.FieldError;

import java.io.IOException;
import java.lang.reflect.Array;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Official Java 17+ client for the Postia API (<a href="https://developers.postia.app/api/">API Docs</a>).
 */
public class PostiaClient {
    public static final String DEFAULT_BASE_URL = "https://pub.postia.app";
    private static final String USER_AGENT = "postia-java/1.2.0";

    private final String apiKey;
    private final String baseUrl;
    private final HttpClient httpClient;
    private final Duration timeout;

    public PostiaClient(String apiKey) {
        this(apiKey, DEFAULT_BASE_URL);
    }

    public PostiaClient(String apiKey, String baseUrl) {
        this(apiKey, baseUrl, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(), Duration.ofSeconds(30));
    }

    public PostiaClient(String apiKey, String baseUrl, HttpClient httpClient) {
        this(apiKey, baseUrl, httpClient, Duration.ofSeconds(30));
    }

    public PostiaClient(String apiKey, String baseUrl, HttpClient httpClient, Duration timeout) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("apiKey must not be blank");
        }
        String resolvedBase = (baseUrl == null || baseUrl.isBlank())
                ? DEFAULT_BASE_URL
                : baseUrl.trim().replaceAll("/+$", "");
        URI.create(resolvedBase);

        this.apiKey = apiKey;
        this.baseUrl = resolvedBase;
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
        this.timeout = Objects.requireNonNull(timeout, "timeout must not be null");
    }

    public static Builder builder(String apiKey) {
        return new Builder(apiKey);
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    // -------------------------------------------------------------------------
    // Account
    // -------------------------------------------------------------------------

    /** GET /v1/me */
    public Map<String, Object> getMe() {
        return request("GET", "/v1/me", null, null, null);
    }

    /** GET /v1/channels */
    public Map<String, Object> listChannels() {
        return request("GET", "/v1/channels", null, null, null);
    }

    // -------------------------------------------------------------------------
    // Posts
    // -------------------------------------------------------------------------

    /** GET /v1/posts */
    public Map<String, Object> listPosts() {
        return listPosts(null, null, null, null);
    }

    /** GET /v1/posts */
    public Map<String, Object> listPosts(Integer limit, String cursor, String status, String q) {
        Map<String, String> query = new LinkedHashMap<>();
        if (limit != null) query.put("limit", String.valueOf(limit));
        if (cursor != null) query.put("cursor", cursor);
        if (status != null) query.put("status", status);
        if (q != null) query.put("q", q);
        return request("GET", "/v1/posts", query, null, null);
    }

    /** POST /v1/posts */
    public Map<String, Object> createPost(Map<String, ?> payload) {
        return createPost(payload, null);
    }

    /** POST /v1/posts */
    public Map<String, Object> createPost(Map<String, ?> payload, String idempotencyKey) {
        Objects.requireNonNull(payload, "payload must not be null");
        return request("POST", "/v1/posts", null, payload, idempotencyKey);
    }

    /** GET /v1/posts/{post_id} */
    public Map<String, Object> getPost(String postId) {
        return request("GET", "/v1/posts/" + encodeSegment(postId, "postId"), null, null, null);
    }

    /** PATCH /v1/posts/{post_id} */
    public Map<String, Object> updatePost(String postId, Map<String, ?> payload) {
        return updatePost(postId, payload, null);
    }

    /** PATCH /v1/posts/{post_id} */
    public Map<String, Object> updatePost(String postId, Map<String, ?> payload, String idempotencyKey) {
        Objects.requireNonNull(payload, "payload must not be null");
        return request("PATCH", "/v1/posts/" + encodeSegment(postId, "postId"), null, payload, idempotencyKey);
    }

    /** DELETE /v1/posts/{post_id} */
    public Map<String, Object> deletePost(String postId) {
        return request("DELETE", "/v1/posts/" + encodeSegment(postId, "postId"), null, null, null);
    }

    /** POST /v1/posts/{post_id}/publish */
    public Map<String, Object> publishPost(String postId) {
        return publishPost(postId, null);
    }

    /** POST /v1/posts/{post_id}/publish */
    public Map<String, Object> publishPost(String postId, String idempotencyKey) {
        return request("POST", "/v1/posts/" + encodeSegment(postId, "postId") + "/publish", null, null, idempotencyKey);
    }

    /** POST /v1/posts/{post_id}/schedule */
    public Map<String, Object> schedulePost(String postId, String scheduleAt) {
        return schedulePost(postId, scheduleAt, null);
    }

    /** POST /v1/posts/{post_id}/schedule */
    public Map<String, Object> schedulePost(String postId, Instant scheduleAt) {
        return schedulePost(postId, Objects.requireNonNull(scheduleAt, "scheduleAt must not be null").toString(), null);
    }

    /** POST /v1/posts/{post_id}/schedule */
    public Map<String, Object> schedulePost(String postId, Instant scheduleAt, String idempotencyKey) {
        return schedulePost(postId, Objects.requireNonNull(scheduleAt, "scheduleAt must not be null").toString(), idempotencyKey);
    }

    /** POST /v1/posts/{post_id}/schedule */
    public Map<String, Object> schedulePost(String postId, String scheduleAt, String idempotencyKey) {
        if (scheduleAt == null || scheduleAt.isBlank()) {
            throw new IllegalArgumentException("scheduleAt must not be blank");
        }
        Map<String, Object> body = Map.of("schedule_at", scheduleAt);
        return request("POST", "/v1/posts/" + encodeSegment(postId, "postId") + "/schedule", null, body, idempotencyKey);
    }

    // -------------------------------------------------------------------------
    // Media
    // -------------------------------------------------------------------------

    /** POST /v1/media/uploads */
    public Map<String, Object> startUpload(String postId, String fileName) {
        return startUpload(postId, fileName, null, null, null);
    }

    /** POST /v1/media/uploads */
    public Map<String, Object> startUpload(String postId, String fileName, Long byteSize, String as) {
        return startUpload(postId, fileName, byteSize, as, null);
    }

    /** POST /v1/media/uploads */
    public Map<String, Object> startUpload(String postId, String fileName, Long byteSize, String as, String idempotencyKey) {
        if (postId == null || postId.isBlank()) {
            throw new IllegalArgumentException("postId must not be blank");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("fileName must not be blank");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("post_id", postId);
        body.put("file_name", fileName);
        if (byteSize != null) body.put("byte_size", byteSize);
        if (as != null) body.put("as", as);
        return request("POST", "/v1/media/uploads", null, body, idempotencyKey);
    }

    /** POST /v1/media/uploads/{upload_id}/complete */
    public Map<String, Object> completeUpload(String uploadId, String postId) {
        return completeUpload(uploadId, postId, null, null, null, null);
    }

    /** POST /v1/media/uploads/{upload_id}/complete */
    public Map<String, Object> completeUpload(String uploadId, String postId, String as, String alt, String fileName) {
        return completeUpload(uploadId, postId, as, alt, fileName, null);
    }

    /** POST /v1/media/uploads/{upload_id}/complete */
    public Map<String, Object> completeUpload(
            String uploadId,
            String postId,
            String as,
            String alt,
            String fileName,
            String idempotencyKey
    ) {
        if (postId == null || postId.isBlank()) {
            throw new IllegalArgumentException("postId must not be blank");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("post_id", postId);
        if (as != null) body.put("as", as);
        if (alt != null) body.put("alt", alt);
        if (fileName != null) body.put("file_name", fileName);
        return request("POST", "/v1/media/uploads/" + encodeSegment(uploadId, "uploadId") + "/complete", null, body, idempotencyKey);
    }

    /** POST /v1/media/from_url */
    public Map<String, Object> addMediaFromUrl(String postId, String url) {
        return addMediaFromUrl(postId, url, null, null);
    }

    /** POST /v1/media/from_url */
    public Map<String, Object> addMediaFromUrl(String postId, String url, String alt) {
        return addMediaFromUrl(postId, url, alt, null);
    }

    /** POST /v1/media/from_url */
    public Map<String, Object> addMediaFromUrl(String postId, String url, String alt, String idempotencyKey) {
        if (postId == null || postId.isBlank()) {
            throw new IllegalArgumentException("postId must not be blank");
        }
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("url must not be blank");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("post_id", postId);
        body.put("url", url);
        if (alt != null) body.put("alt", alt);
        return request("POST", "/v1/media/from_url", null, body, idempotencyKey);
    }

    // -------------------------------------------------------------------------
    // Analytics
    // -------------------------------------------------------------------------

    /** GET /v1/analytics */
    public Map<String, Object> getAnalytics() {
        return getAnalytics(null, null);
    }

    /** GET /v1/analytics */
    public Map<String, Object> getAnalytics(Integer days, String channelId) {
        Map<String, String> query = new LinkedHashMap<>();
        if (days != null) query.put("days", String.valueOf(days));
        if (channelId != null) query.put("channel_id", channelId);
        return request("GET", "/v1/analytics", query, null, null);
    }

    /**
     * GET /v1/analytics, filtered by period, networks and channels.
     *
     * <p>Returns {@code publishing}, {@code audience} and {@code posts}: views, reach, likes, comments,
     * shares, saves and clicks, null when the network does not give a number.
     *
     * @param days       last N days, or null; ignored when {@code from} is set
     * @param channelIds channel ids from listChannels, or null for all
     * @param networks   networks such as "telegram", or null for all
     * @param from       period start (ISO 8601 date or date-time), or null
     * @param to         period end, inclusive, or null for now
     */
    public Map<String, Object> getAnalytics(Integer days, java.util.List<String> channelIds,
            java.util.List<String> networks, String from, String to) {
        Map<String, String> query = new LinkedHashMap<>();
        if (days != null) query.put("days", String.valueOf(days));
        if (channelIds != null && !channelIds.isEmpty()) query.put("channel_id", String.join(",", channelIds));
        if (networks != null && !networks.isEmpty()) query.put("network", String.join(",", networks));
        if (from != null) query.put("from", from);
        if (to != null) query.put("to", to);
        return request("GET", "/v1/analytics", query, null, null);
    }

    // -------------------------------------------------------------------------
    // Webhooks
    // -------------------------------------------------------------------------

    /** GET /v1/webhooks */
    public Map<String, Object> listWebhooks() {
        return request("GET", "/v1/webhooks", null, null, null);
    }

    /** POST /v1/webhooks */
    public Map<String, Object> createWebhook(String url, List<String> events) {
        return createWebhook(url, events, null);
    }

    /** POST /v1/webhooks */
    public Map<String, Object> createWebhook(String url, List<String> events, String idempotencyKey) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("url must not be blank");
        }
        Objects.requireNonNull(events, "events must not be null");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", url);
        body.put("events", events);
        return request("POST", "/v1/webhooks", null, body, idempotencyKey);
    }

    /** GET /v1/webhooks/{webhook_id} */
    public Map<String, Object> getWebhook(String webhookId) {
        return request("GET", "/v1/webhooks/" + encodeSegment(webhookId, "webhookId"), null, null, null);
    }

    /** PATCH /v1/webhooks/{webhook_id} */
    public Map<String, Object> updateWebhook(String webhookId, Map<String, ?> payload) {
        return updateWebhook(webhookId, payload, null);
    }

    /** PATCH /v1/webhooks/{webhook_id} */
    public Map<String, Object> updateWebhook(String webhookId, Map<String, ?> payload, String idempotencyKey) {
        Objects.requireNonNull(payload, "payload must not be null");
        return request("PATCH", "/v1/webhooks/" + encodeSegment(webhookId, "webhookId"), null, payload, idempotencyKey);
    }

    /** DELETE /v1/webhooks/{webhook_id} */
    public Map<String, Object> deleteWebhook(String webhookId) {
        return request("DELETE", "/v1/webhooks/" + encodeSegment(webhookId, "webhookId"), null, null, null);
    }

    /** POST /v1/webhooks/{webhook_id}/rotate_secret */
    public Map<String, Object> rotateWebhookSecret(String webhookId) {
        return rotateWebhookSecret(webhookId, null);
    }

    /** POST /v1/webhooks/{webhook_id}/rotate_secret */
    public Map<String, Object> rotateWebhookSecret(String webhookId, String idempotencyKey) {
        return request("POST", "/v1/webhooks/" + encodeSegment(webhookId, "webhookId") + "/rotate_secret", null, null, idempotencyKey);
    }

    /** POST /v1/webhooks/{webhook_id}/test */
    public Map<String, Object> testWebhook(String webhookId) {
        return testWebhook(webhookId, null);
    }

    /** POST /v1/webhooks/{webhook_id}/test */
    public Map<String, Object> testWebhook(String webhookId, String idempotencyKey) {
        return request("POST", "/v1/webhooks/" + encodeSegment(webhookId, "webhookId") + "/test", null, null, idempotencyKey);
    }

    /** GET /v1/webhooks/{webhook_id}/deliveries */
    public Map<String, Object> listWebhookDeliveries(String webhookId) {
        return listWebhookDeliveries(webhookId, null, null);
    }

    /** GET /v1/webhooks/{webhook_id}/deliveries */
    public Map<String, Object> listWebhookDeliveries(String webhookId, Integer limit, String cursor) {
        Map<String, String> query = new LinkedHashMap<>();
        if (limit != null) query.put("limit", String.valueOf(limit));
        if (cursor != null) query.put("cursor", cursor);
        return request("GET", "/v1/webhooks/" + encodeSegment(webhookId, "webhookId") + "/deliveries", query, null, null);
    }

    /** POST /v1/webhooks/{webhook_id}/deliveries/{delivery_id}/redeliver */
    public Map<String, Object> redeliverWebhook(String webhookId, String deliveryId) {
        return redeliverWebhook(webhookId, deliveryId, null);
    }

    /** POST /v1/webhooks/{webhook_id}/deliveries/{delivery_id}/redeliver */
    public Map<String, Object> redeliverWebhook(String webhookId, String deliveryId, String idempotencyKey) {
        return request(
                "POST",
                "/v1/webhooks/" + encodeSegment(webhookId, "webhookId") + "/deliveries/" + encodeSegment(deliveryId, "deliveryId") + "/redeliver",
                null,
                null,
                idempotencyKey
        );
    }

    // -------------------------------------------------------------------------
    // HTTP Transport & Problem+JSON Handling
    // -------------------------------------------------------------------------

    private Map<String, Object> request(
            String method,
            String path,
            Map<String, String> query,
            Object body,
            String idempotencyKey
    ) {
        URI uri = buildUri(path, query);
        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("Authorization", "Bearer " + apiKey)
                .header("Accept", "application/json, application/problem+json")
                .header("User-Agent", USER_AGENT);

        if (idempotencyKey != null && !idempotencyKey.isEmpty() && ("POST".equals(method) || "PATCH".equals(method))) {
            reqBuilder.header("Idempotency-Key", idempotencyKey);
        }

        if (body != null) {
            reqBuilder.header("Content-Type", "application/json");
            String json = JsonCodec.stringify(body);
            reqBuilder.method(method, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
        } else {
            reqBuilder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        HttpResponse<String> response;
        try {
            response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PostiaException("Postia API request interrupted", e);
        } catch (IOException e) {
            throw new PostiaException("Postia API request failed: " + e.getMessage(), e);
        }

        int statusCode = response.statusCode();
        String rawBody = response.body() == null ? "" : response.body();

        if (statusCode >= 200 && statusCode < 300) {
            if (rawBody.isBlank()) {
                return Map.of();
            }
            Object parsed = JsonCodec.parse(rawBody);
            if (parsed instanceof Map<?, ?> map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = (Map<String, Object>) map;
                return result;
            }
            return Map.of("data", parsed);
        }

        throw buildProblemException(statusCode, response, rawBody);
    }

    private static PostiaException buildProblemException(int statusCode, HttpResponse<String> response, String rawBody) {
        Integer retryAfter = response.headers().firstValue("Retry-After")
                .map(PostiaClient::parseIntOrNull)
                .orElse(null);
        String headerRequestId = response.headers().firstValue("X-Request-Id").orElse(null);

        if (!rawBody.isBlank()) {
            try {
                Object parsed = JsonCodec.parse(rawBody);
                if (parsed instanceof Map<?, ?> map) {
                    int status = map.get("status") instanceof Number n ? n.intValue() : statusCode;
                    String type = asString(map.get("type"));
                    String title = asString(map.get("title"));
                    String detail = asString(map.get("detail"));
                    String requestId = asString(map.get("request_id"));
                    if (requestId == null) {
                        requestId = headerRequestId;
                    }
                    List<FieldError> errors = parseFieldErrors(map.get("errors"));
                    return new PostiaException(status, type, title, detail, requestId, errors, retryAfter, rawBody);
                }
            } catch (RuntimeException ignored) {
                // Fall back to plain HTTP exception below.
            }
        }

        return new PostiaException(
                statusCode,
                null,
                "HTTP " + statusCode,
                rawBody.isBlank() ? null : rawBody,
                headerRequestId,
                List.of(),
                retryAfter,
                rawBody
        );
    }

    private static List<FieldError> parseFieldErrors(Object rawErrors) {
        if (!(rawErrors instanceof List<?> list)) {
            return List.of();
        }
        List<FieldError> result = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> m) {
                String field = asString(m.get("field"));
                String message = asString(m.get("message"));
                result.add(new FieldError(field == null ? "" : field, message == null ? "" : message));
            }
        }
        return result;
    }

    private static String asString(Object value) {
        return value instanceof String s ? s : null;
    }

    private static Integer parseIntOrNull(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private URI buildUri(String path, Map<String, String> query) {
        StringBuilder sb = new StringBuilder(baseUrl).append(path);
        if (query != null && !query.isEmpty()) {
            sb.append('?');
            boolean first = true;
            for (Map.Entry<String, String> entry : query.entrySet()) {
                if (!first) sb.append('&');
                first = false;
                sb.append(urlEncode(entry.getKey())).append('=').append(urlEncode(entry.getValue()));
            }
        }
        return URI.create(sb.toString());
    }

    private static String encodeSegment(String value, String paramName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(paramName + " must not be blank");
        }
        return urlEncode(value);
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    public static final class Builder {
        private final String apiKey;
        private String baseUrl = DEFAULT_BASE_URL;
        private HttpClient httpClient;
        private Duration timeout = Duration.ofSeconds(30);

        private Builder(String apiKey) {
            this.apiKey = apiKey;
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder httpClient(HttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public PostiaClient build() {
            HttpClient client = this.httpClient != null
                    ? this.httpClient
                    : HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            return new PostiaClient(apiKey, baseUrl, client, timeout);
        }
    }

    // -------------------------------------------------------------------------
    // Self-contained RFC 8259 JSON Codec (zero external dependencies)
    // -------------------------------------------------------------------------

    static final class JsonCodec {
        private final String input;
        private int pos;

        private JsonCodec(String input) {
            this.input = input;
        }

        static String stringify(Object value) {
            StringBuilder sb = new StringBuilder();
            writeValue(sb, value);
            return sb.toString();
        }

        static Object parse(String json) {
            JsonCodec parser = new JsonCodec(json);
            parser.skipWhitespace();
            Object value = parser.readValue();
            parser.skipWhitespace();
            if (parser.pos != parser.input.length()) {
                throw new IllegalArgumentException("Unexpected trailing JSON content at index " + parser.pos);
            }
            return value;
        }

        private static void writeValue(StringBuilder sb, Object value) {
            if (value == null) {
                sb.append("null");
            } else if (value instanceof String s) {
                writeString(sb, s);
            } else if (value instanceof Boolean b) {
                sb.append(b ? "true" : "false");
            } else if (value instanceof Number n) {
                if (value instanceof Double d && (!Double.isFinite(d))) {
                    throw new IllegalArgumentException("Non-finite double cannot be serialized to JSON");
                }
                if (value instanceof Float f && (!Float.isFinite(f))) {
                    throw new IllegalArgumentException("Non-finite float cannot be serialized to JSON");
                }
                sb.append(n);
            } else if (value instanceof Instant instant) {
                writeString(sb, instant.toString());
            } else if (value instanceof Map<?, ?> map) {
                sb.append('{');
                boolean first = true;
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (!first) sb.append(',');
                    first = false;
                    writeString(sb, String.valueOf(entry.getKey()));
                    sb.append(':');
                    writeValue(sb, entry.getValue());
                }
                sb.append('}');
            } else if (value instanceof Iterable<?> iterable) {
                sb.append('[');
                boolean first = true;
                for (Object item : iterable) {
                    if (!first) sb.append(',');
                    first = false;
                    writeValue(sb, item);
                }
                sb.append(']');
            } else if (value.getClass().isArray()) {
                sb.append('[');
                int len = Array.getLength(value);
                for (int i = 0; i < len; i++) {
                    if (i > 0) sb.append(',');
                    writeValue(sb, Array.get(value, i));
                }
                sb.append(']');
            } else {
                writeString(sb, value.toString());
            }
        }

        private static void writeString(StringBuilder sb, String s) {
            sb.append('"');
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '"' -> sb.append("\\\"");
                    case '\\' -> sb.append("\\\\");
                    case '\b' -> sb.append("\\b");
                    case '\f' -> sb.append("\\f");
                    case '\n' -> sb.append("\\n");
                    case '\r' -> sb.append("\\r");
                    case '\t' -> sb.append("\\t");
                    default -> {
                        if (c < 0x20) {
                            sb.append(String.format("\\u%04x", (int) c));
                        } else {
                            sb.append(c);
                        }
                    }
                }
            }
            sb.append('"');
        }

        private Object readValue() {
            skipWhitespace();
            if (pos >= input.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON input");
            }
            char c = input.charAt(pos);
            return switch (c) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> readLiteral("true", Boolean.TRUE);
                case 'f' -> readLiteral("false", Boolean.FALSE);
                case 'n' -> readLiteral("null", null);
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        yield readNumber();
                    }
                    throw new IllegalArgumentException("Unexpected character '" + c + "' at index " + pos);
                }
            };
        }

        private Map<String, Object> readObject() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = readString();
                skipWhitespace();
                expect(':');
                Object val = readValue();
                map.put(key, val);
                skipWhitespace();
                if (peek('}')) {
                    pos++;
                    return map;
                }
                expect(',');
            }
        }

        private List<Object> readArray() {
            expect('[');
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return list;
            }
            while (true) {
                list.add(readValue());
                skipWhitespace();
                if (peek(']')) {
                    pos++;
                    return list;
                }
                expect(',');
            }
        }

        private String readString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < input.length()) {
                char c = input.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= input.length()) {
                        throw new IllegalArgumentException("Unterminated escape in JSON string");
                    }
                    char esc = input.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > input.length()) {
                                throw new IllegalArgumentException("Invalid unicode escape in JSON string");
                            }
                            int code = Integer.parseInt(input.substring(pos, pos + 4), 16);
                            sb.append((char) code);
                            pos += 4;
                        }
                        default -> throw new IllegalArgumentException("Invalid escape '\\" + esc + "'");
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string");
        }

        private Number readNumber() {
            int start = pos;
            if (peek('-')) pos++;
            readDigits();
            boolean isFloat = false;
            if (peek('.')) {
                isFloat = true;
                pos++;
                readDigits();
            }
            if (peek('e') || peek('E')) {
                isFloat = true;
                pos++;
                if (peek('+') || peek('-')) pos++;
                readDigits();
            }
            String numStr = input.substring(start, pos);
            if (!isFloat) {
                try {
                    return Long.parseLong(numStr);
                } catch (NumberFormatException ignored) {
                    return Double.parseDouble(numStr);
                }
            }
            return Double.parseDouble(numStr);
        }

        private void readDigits() {
            int start = pos;
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                pos++;
            }
            if (pos == start) {
                throw new IllegalArgumentException("Expected digit at index " + pos);
            }
        }

        private Object readLiteral(String literal, Object value) {
            if (!input.startsWith(literal, pos)) {
                throw new IllegalArgumentException("Expected '" + literal + "' at index " + pos);
            }
            pos += literal.length();
            return value;
        }

        private void skipWhitespace() {
            while (pos < input.length()) {
                char c = input.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                    pos++;
                } else {
                    break;
                }
            }
        }

        private boolean peek(char expected) {
            return pos < input.length() && input.charAt(pos) == expected;
        }

        private void expect(char expected) {
            if (pos >= input.length() || input.charAt(pos) != expected) {
                throw new IllegalArgumentException("Expected '" + expected + "' at index " + pos);
            }
            pos++;
        }
    }
}
