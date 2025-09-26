// QuizJsonSchema.java
package com.AskViaGpt.AQuizProject.services.ollama;

import java.util.Map;

public class QuizJsonSchema {
    @SuppressWarnings("unchecked")
    public static Map<String, Object> schema() {
        return Map.of(
                "type", "object",
                "additionalProperties", false,
                "properties", Map.of(
                        "questions", Map.of(
                                "type", "array",
                                "minItems", 1,
                                "items", Map.of(
                                        "type", "object",
                                        "additionalProperties", false,
                                        "properties", Map.of(
                                                "questionType",
                                                Map.of("type", "string", "enum",
                                                        new String[] { "MCQ", "CODE", "TRUE_FALSE", "FILL_BLANK",
                                                                "PATTERN" }),
                                                "questionText", Map.of("type", "string", "minLength", 5),
                                                "options", Map.of("type", "array", "items", Map.of("type", "string")),
                                                "correctAnswer", Map.of("type", "string", "minLength", 1),
                                                "explanation", Map.of("type", "string", "minLength", 1),
                                                "codeSnippet", Map.of("type", "string")),
                                        "required",
                                        new String[] { "questionType", "questionText", "options", "correctAnswer",
                                                "explanation", "codeSnippet" }))),
                "required", new String[] { "questions" });
    }
}
