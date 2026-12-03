package app.postia.sdk;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Exception thrown when the Postia API returns a non-success HTTP status code
 * or an HTTP transport error occurs. Parses RFC 9457 {@code application/problem+json}
 * responses when present.
 */
public class PostiaException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * A field-level validation error returned inside an RFC 9457 Problem Details payload.
     */
    public record FieldError(String field, String message) {
    }

    private final int status;
    private final String type;
    private final String title;
    private final String detail;
    private final String requestId;
    private final List<FieldError> errors;
    private final Integer retryAfter;
    private final String rawBody;

    public PostiaException(
            int status,
            String type,
            String title,
            String detail,
            String requestId,
            List<FieldError> errors,
            Integer retryAfter,
            String rawBody
    ) {
        super(buildMessage(status, title, detail, requestId, errors));
        this.status = status;
        this.type = type;
        this.title = title;
        this.detail = detail;
        this.requestId = requestId;
        this.errors = errors == null ? List.of() : Collections.unmodifiableList(errors);
        this.retryAfter = retryAfter;
        this.rawBody = rawBody;
    }

    public PostiaException(String message, Throwable cause) {
        super(message, cause);
        this.status = 0;
        this.type = null;
        this.title = null;
        this.detail = message;
        this.requestId = null;
        this.errors = List.of();
        this.retryAfter = null;
        this.rawBody = null;
    }

    public int getStatus() {
        return status;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getDetail() {
        return detail;
    }

    public String getRequestId() {
        return requestId;
    }

    public List<FieldError> getErrors() {
        return errors;
    }

    public Integer getRetryAfter() {
        return retryAfter;
    }

    public String getRawBody() {
        return rawBody;
    }

    private static String buildMessage(
            int status,
            String title,
            String detail,
            String requestId,
            List<FieldError> errors
    ) {
        StringBuilder sb = new StringBuilder();
        if (status > 0) {
            sb.append('[').append(status).append("] ");
        }
        if (title != null && !title.isBlank()) {
            sb.append(title);
        } else if (detail != null && !detail.isBlank()) {
            sb.append(detail);
        } else {
            sb.append("Postia API request failed");
        }
        if (title != null && !title.isBlank() && detail != null && !detail.isBlank() && !detail.equals(title)) {
            sb.append(" - ").append(detail);
        }
        if (requestId != null && !requestId.isBlank()) {
            sb.append(" (request_id: ").append(requestId).append(')');
        }
        if (errors != null && !errors.isEmpty()) {
            String joined = errors.stream()
                    .map(e -> e.field() + ": " + e.message())
                    .collect(Collectors.joining("; "));
            sb.append(" [").append(joined).append(']');
        }
        return sb.toString();
    }
}
