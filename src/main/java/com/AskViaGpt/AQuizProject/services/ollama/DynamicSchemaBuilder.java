// package com.AskViaGpt.AQuizProject.services.ollama;

// import java.util.*;

// public class DynamicSchemaBuilder {

//     public static Map<String, Object> buildSchema(int totalCount,
//                                                   List<String> types,
//                                                   int mcqMinOptions,
//                                                   int mcqMaxOptions,
//                                                   boolean enforceTrueFalse,
//                                                   boolean includeCodeSnippet,
//                                                   Map<String, Integer> typeCounts,
//                                                   boolean strict) {

//         Map<String, Object> schema = new LinkedHashMap<>();
//         schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
//         schema.put("type", "object");

//         Map<String, Object> props = new LinkedHashMap<>();
//         Map<String, Object> questions = new LinkedHashMap<>();

//         questions.put("type", "array");

//         // Total count constraints
//         questions.put("maxItems", totalCount);
//         if (strict) {
//             questions.put("minItems", totalCount);
//         }

//         // Items definition
//         Map<String, Object> itemSchema = new LinkedHashMap<>();
//         itemSchema.put("type", "object");

//         Map<String, Object> qProps = new LinkedHashMap<>();
//         qProps.put("questionType", Map.of("type", "string", "enum", types));
//         qProps.put("questionText", Map.of("type", "string", "minLength", 5));
//         qProps.put("options", Map.of("type", "array", "items", Map.of("type", "string")));
//         qProps.put("correctAnswer", Map.of("type", "string"));
//         qProps.put("explanation", Map.of("type", "string"));
//         qProps.put("codeSnippet", Map.of("type", "string"));

//         itemSchema.put("properties", qProps);
//         itemSchema.put("required", List.of("questionType", "questionText", "options", "correctAnswer", "explanation", "codeSnippet"));

//         questions.put("items", itemSchema);

//         // Per-type constraints
//         if (typeCounts != null && !typeCounts.isEmpty()) {
//             List<Map<String, Object>> containsList = new ArrayList<>();
//             for (Map.Entry<String, Integer> e : typeCounts.entrySet()) {
//                 String type = e.getKey();
//                 int count = e.getValue();

//                 Map<String, Object> contains = new LinkedHashMap<>();
//                 contains.put("required", List.of("questionType"));
//                 contains.put("properties", Map.of("questionType", Map.of("const", type)));

//                 Map<String, Object> containsWrapper = new LinkedHashMap<>();
//                 containsWrapper.put("contains", contains);
//                 containsWrapper.put("maxContains", count);
//                 if (strict) {
//                     containsWrapper.put("minContains", count);
//                 }
//                 containsList.add(containsWrapper);
//             }
//             // Merge all contains constraints into questions
//             // JSON Schema doesn't allow multiple contains directly, so we rely on validator supporting multiple constraints
//             containsList.forEach(c -> questions.putAll(c));
//         }

//         props.put("questions", questions);
//         schema.put("properties", props);
//         schema.put("required", List.of("questions"));

//         return schema;
//     }
// }





package com.AskViaGpt.AQuizProject.services.ollama;

import java.util.*;

public class DynamicSchemaBuilder {

    public static Map<String, Object> buildSchema(int totalCount,
                                                  List<String> types,
                                                  int mcqMinOptions,
                                                  int mcqMaxOptions,
                                                  boolean enforceTrueFalse,
                                                  boolean includeCodeSnippet,
                                                  Map<String, Integer> typeCounts,
                                                  boolean strict) {

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
        schema.put("type", "object");

        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> questions = new LinkedHashMap<>();

        questions.put("type", "array");

        // Total count constraints
        questions.put("maxItems", totalCount);
        if (strict) {
            questions.put("minItems", totalCount);
        }

        // Items definition
        Map<String, Object> itemSchema = new LinkedHashMap<>();
        itemSchema.put("type", "object");

        Map<String, Object> qProps = new LinkedHashMap<>();
        qProps.put("questionType", Map.of("type", "string", "enum", types));
        qProps.put("questionText", Map.of("type", "string", "minLength", 5));
        qProps.put("options", Map.of("type", "array", "items", Map.of("type", "string")));
        qProps.put("correctAnswer", Map.of("type", "string"));
        qProps.put("explanation", Map.of("type", "string"));
        qProps.put("codeSnippet", Map.of("type", "string"));
        qProps.put("difficulty", Map.of("type", "string", "enum", List.of("easy", "medium", "hard")));
itemSchema.put("required", List.of(
    "questionType", "questionText", "options", "correctAnswer", "explanation", "codeSnippet", "difficulty"
));


        itemSchema.put("properties", qProps);
        itemSchema.put("required", List.of("questionType", "questionText", "options", "correctAnswer", "explanation", "codeSnippet"));

        questions.put("items", itemSchema);

        // Per-type constraints
        if (typeCounts != null && !typeCounts.isEmpty()) {
            List<Map<String, Object>> containsList = new ArrayList<>();
            for (Map.Entry<String, Integer> e : typeCounts.entrySet()) {
                String type = e.getKey();
                int count = e.getValue();

                Map<String, Object> contains = new LinkedHashMap<>();
                contains.put("required", List.of("questionType"));
                contains.put("properties", Map.of("questionType", Map.of("const", type)));

                Map<String, Object> containsWrapper = new LinkedHashMap<>();
                containsWrapper.put("contains", contains);
                containsWrapper.put("maxContains", count);
                if (strict) {
                    containsWrapper.put("minContains", count);
                }
                containsList.add(containsWrapper);
            }
            // Merge all contains constraints into questions
            // JSON Schema doesn't allow multiple contains directly, so we rely on validator supporting multiple constraints
            containsList.forEach(c -> questions.putAll(c));
        }

        props.put("questions", questions);
        schema.put("properties", props);
        schema.put("required", List.of("questions"));

        return schema;
    }
}




