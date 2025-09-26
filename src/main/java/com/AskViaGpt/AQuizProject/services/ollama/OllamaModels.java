// OllamaModels.java
package com.AskViaGpt.AQuizProject.services.ollama;

import java.util.List;
import java.util.Map;

public class OllamaModels {

    public record Message(String role, String content) {
    }

    public record ChatRequest(
            String model,
            List<Message> messages,
            Object format, // JSON schema object
            Map<String, Object> options, // temperature, num_ctx, etc.
            boolean stream,
            String keep_alive // e.g., "30m"
    ) {
    }

    // Minimal response mapping we need
    public record ChatResponse(Message message) {
    }
}
