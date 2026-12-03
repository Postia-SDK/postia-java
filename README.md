# Postia Java SDK

[![Official Postia SDK](https://img.shields.io/badge/Postia-Official%20SDK-000000?style=flat-square)](https://developers.postia.app/)

Official Java 17+ client for the [Postia API](https://developers.postia.app/api/) built on `java.net.http.HttpClient` with zero external runtime dependencies.

## Requirements

- Java 17 or higher

## Build

```bash
mvn package
```

## Quick Start

```java
import app.postia.sdk.PostiaClient;
import app.postia.sdk.PostiaException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Example {
    public static void main(String[] args) {
        PostiaClient client = PostiaClient.builder(System.getenv("POSTIA_API_KEY"))
                .baseUrl("https://pub.postia.app") // optional, default
                .build();

        // Check caller and credits
        Map<String, Object> me = client.getMe();
        System.out.println("Credits: " + me.get("credits"));

        // List connected channels
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> channels = (List<Map<String, Object>>) client.listChannels().get("data");
        String channelId = (String) channels.get(0).get("channel_id");

        // Create and schedule a post with an idempotency key
        Map<String, Object> post = client.createPost(
                Map.of(
                        "text", "Hello from Java!",
                        "channel_ids", List.of(channelId),
                        "schedule_at", "2026-12-24T09:00:00Z"
                ),
                "post-hello-1"
        );
        String postId = (String) post.get("post_id");

        // Clear a nullable field on a draft using explicit null
        Map<String, Object> patch = new HashMap<>();
        patch.put("title", null);
        client.updatePost(postId, patch);
    }
}
```

## Error Handling

All non-2xx responses throw `PostiaException` parsed from RFC 9457 `application/problem+json`:

```java
try {
    client.createPost(Map.of("text", ""));
} catch (PostiaException e) {
    System.err.printf("[%d] %s (request_id: %s)%n", e.getStatus(), e.getTitle(), e.getRequestId());
    for (PostiaException.FieldError err : e.getErrors()) {
        System.err.printf("  %s: %s%n", err.field(), err.message());
    }
}
```

## Endpoints Covered

- **Account**: `getMe`, `listChannels`
- **Posts**: `listPosts`, `createPost`, `getPost`, `updatePost`, `deletePost`, `publishPost`, `schedulePost`
- **Media**: `startUpload`, `completeUpload`, `addMediaFromUrl`
- **Analytics**: `getAnalytics`
- **Webhooks**: `listWebhooks`, `createWebhook`, `getWebhook`, `updateWebhook`, `deleteWebhook`, `rotateWebhookSecret`, `testWebhook`, `listWebhookDeliveries`, `redeliverWebhook`

## License

MIT
