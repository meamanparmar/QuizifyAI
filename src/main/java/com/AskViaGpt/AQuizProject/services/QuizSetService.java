
package com.AskViaGpt.AQuizProject.services;

import com.AskViaGpt.AQuizProject.config.WebClientConfig;
import com.AskViaGpt.AQuizProject.dto.GenerateQuizRequest;
import com.AskViaGpt.AQuizProject.dto.GeneratedQuestionDto;
import com.AskViaGpt.AQuizProject.entities.Question;
import com.AskViaGpt.AQuizProject.entities.QuestionType;
import com.AskViaGpt.AQuizProject.entities.QuizSet;
import com.AskViaGpt.AQuizProject.entities.Status;
import com.AskViaGpt.AQuizProject.repositories.QuestionRepository;
import com.AskViaGpt.AQuizProject.repositories.QuizSetRepository;
import com.AskViaGpt.AQuizProject.services.ollama.DynamicSchemaBuilder;
import com.AskViaGpt.AQuizProject.services.ollama.OllamaModels.ChatRequest;
import com.AskViaGpt.AQuizProject.services.ollama.OllamaModels.Message;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

@Service
@RequiredArgsConstructor
@Slf4j
public class QuizSetService {

    private final WebClientConfig webClientConfig; // Injected for dynamic timeouts
    private final QuizSetRepository quizSetRepository;
    private final QuestionRepository questionRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String MODEL = "llama3.2:1b";
    private static final int DEFAULT_COUNT = 10;

    // ===================== Public API =====================

    public Mono<String> generateQuiz(String prompt) {
        GenerateQuizRequest req = new GenerateQuizRequest();
        req.setPrompt(prompt);
        req.setCount(DEFAULT_COUNT);
        req.setTypes(List.of("MCQ", "TRUE_FALSE"));
        return generateJsonNode(req).map(JsonNode::toPrettyString);
    }

    public Mono<List<GeneratedQuestionDto>> generateQuizAsDto(String prompt) {
        GenerateQuizRequest req = new GenerateQuizRequest();
        req.setPrompt(prompt);
        req.setCount(DEFAULT_COUNT);
        req.setTypes(List.of("MCQ", "TRUE_FALSE"));
        return generateJsonNode(req).map(this::mapToDtoList);
    }

    public Mono<List<GeneratedQuestionDto>> generateDynamic(@NotNull GenerateQuizRequest req) {
        return generateJsonNode(req).map(this::mapToDtoList);
    }

    public Mono<String> generateJson(@NotNull GenerateQuizRequest req) {
        return generateJsonNode(req).map(JsonNode::toString);
    }

    public List<GeneratedQuestionDto> mapToDtoListFromString(String jsonContent) {
        try {
            JsonNode node = objectMapper.readTree(jsonContent);
            return mapToDtoList(node);
        } catch (Exception e) {
            throw new RuntimeException("Failed to map JSON to DTO list", e);
        }
    }

    public QuizSet saveQuizSet(String prompt, List<GeneratedQuestionDto> dtos, String rawJson, String difficulty) {
        QuizSet qs = new QuizSet();
        qs.setPrompt(prompt);
        qs.setTitle("Quiz - " + Instant.now());
        qs.setStatus(Status.READY);
        qs.setRawResponse(rawJson);

        int pos = 1;
        for (GeneratedQuestionDto d : dtos) {
            Question q = new Question();
            q.setPosition(pos++);
            q.setType(QuestionType.valueOf(d.getQuestionType().toUpperCase()));
            q.setText(d.getQuestionText());
            try {
                q.setOptions(objectMapper.writeValueAsString(
                        Optional.ofNullable(d.getOptions()).orElseGet(List::of)));
            } catch (Exception ignored) {
            }
            q.setCorrectAnswer(d.getCorrectAnswer());
            q.setExplanation(d.getExplanation());
            q.setCodeSnippet(Optional.ofNullable(d.getCodeSnippet()).orElse(""));
            q.setDifficulty(difficulty);
            q.setQuizSet(qs);
            qs.getQuestions().add(q);
        }
        return quizSetRepository.save(qs);
    }

    // ===================== Core generation =====================

    private Mono<JsonNode> generateJsonNode(GenerateQuizRequest req) {
        int effectiveCount = (req.getTypeCounts() != null && !req.getTypeCounts().isEmpty())
                ? req.getTypeCounts().values().stream().mapToInt(Integer::intValue).sum()
                : Math.max(req.getCount(), 1);

        // First pass: lenient schema (no minItems/minContains)
        Map<String, Object> schemaLenient = DynamicSchemaBuilder.buildSchema(
                effectiveCount,
                req.getTypes(),
                def(req.getMcqMinOptions(), 4),
                def(req.getMcqMaxOptions(), 4),
                def(req.getEnforceTrueFalse(), true),
                def(req.getIncludeCodeSnippet(), true),
                req.getTypeCounts(),
                false // lenient
        );

        // Final pass: strict schema (exact min/max counts)
        Map<String, Object> schemaStrict = DynamicSchemaBuilder.buildSchema(
                effectiveCount,
                req.getTypes(),
                def(req.getMcqMinOptions(), 4),
                def(req.getMcqMaxOptions(), 4),
                def(req.getEnforceTrueFalse(), true),
                def(req.getIncludeCodeSnippet(), true),
                req.getTypeCounts(),
                true // strict
        );

        List<Message> messages = buildMessages(req);
        Map<String, Object> options = Map.of(
                "temperature", 0.1,
                "top_p", 0.9,
                "repeat_penalty", 1.1,
                "num_ctx", 4096,
                "seed", 42);

        ChatRequest chatRequest = new ChatRequest(MODEL, messages, schemaLenient, options, false, "30m");

        return callOllama(chatRequest, req)
                .flatMap(raw -> parseEnvelopeToContent(raw)
                        .onErrorResume(parseErr -> repairOnce(req, schemaLenient, options, messages, null,
                                "Parse failed: " + parseErr.getMessage())))
                .map(json -> normalizeAllQuestions(json, req))
                .map(json -> coerceTrueFalseIfPossible(json, def(req.getEnforceTrueFalse(), true)))
                .map(json -> trimToTypeCounts(json, req))
                .flatMap(contentJson -> {
                    // ✅ Pre‑check for missing types before strict validation
                    if (req.getTypeCounts() != null && !req.getTypeCounts().isEmpty()) {
                        Map<String, Integer> missing = missingByType(contentJson, req.getTypeCounts());
                        if (!missing.isEmpty()) {
                            return generateMissingQuestions(missing, req, schemaLenient, options, messages, contentJson)
                                    .map(json -> trimToTypeCounts(json, req))
                                    .flatMap(json -> validateSchema(json, schemaStrict)); // strict here
                        }
                    }
                    // No missing types, go straight to strict validation
                    return validateSchema(contentJson, schemaStrict)
                            .onErrorResume(valErr -> repairOnce(req, schemaLenient, options, messages, contentJson,
                                    "Schema validation failed: " + valErr.getMessage()));
                })
                .flatMap(json -> {
                    try {
                        semanticValidation(json, req);
                        normalizeCodeSnippets(json, def(req.getIncludeCodeSnippet(), true));
                        return Mono.just(json);
                    } catch (IllegalArgumentException e) {
                        return repairOnce(req, schemaLenient, options, messages, json,
                                "Semantic validation: " + e.getMessage());
                    }
                });
    }

    // ===================== Dynamic timeout Ollama call =====================

    private WebClient getClientForRequest(GenerateQuizRequest req) {
        int totalQuestions = (req.getTypeCounts() != null && !req.getTypeCounts().isEmpty())
                ? req.getTypeCounts().values().stream().mapToInt(Integer::intValue).sum()
                : req.getCount();

        long readTimeout = webClientConfig.getDefaultReadTimeoutMs();
        long responseTimeout = webClientConfig.getDefaultResponseTimeoutMs();

        if (totalQuestions > 20) {
            readTimeout = 180000;
            responseTimeout = 180000;
        }
        if (totalQuestions > 40) {
            readTimeout = 300000;
            responseTimeout = 300000;
        }

        return webClientConfig.buildWebClient(readTimeout, responseTimeout);
    }

    private Mono<String> callOllama(ChatRequest chatRequest, GenerateQuizRequest req) {
        return getClientForRequest(req)
                .post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(chatRequest)
                .retrieve()
                .bodyToMono(String.class)
                .retryWhen(Retry.backoff(1, java.time.Duration.ofSeconds(1)).transientErrors(true));
    }

    // ===================== Parsing & Validation =====================

    private Mono<JsonNode> parseEnvelopeToContent(String raw) {
        try {
            JsonNode root = objectMapper.readTree(raw);
            String content = root.path("message").path("content").asText(null);
            if (content == null) {
                return Mono.error(new IllegalStateException("Missing message.content from Ollama response"));
            }
            JsonNode contentJson = objectMapper.readTree(content);
            if (contentJson.isArray()) {
                ObjectNode wrapper = objectMapper.createObjectNode();
                wrapper.set("questions", contentJson);
                return Mono.just(wrapper);
            }
            if (!contentJson.has("questions") || !contentJson.get("questions").isArray()) {
                return Mono.error(new IllegalStateException("Content JSON missing 'questions' array"));
            }
            return Mono.just(contentJson);
        } catch (Exception e) {
            return Mono.error(new IllegalStateException("Failed to parse Ollama response content as JSON", e));
        }
    }

    private Mono<JsonNode> validateSchema(JsonNode json, Map<String, Object> schemaMap) {
        JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
        JsonSchema schema = factory.getSchema(objectMapper.valueToTree(schemaMap));
        Set<ValidationMessage> errors = schema.validate(json);
        if (!errors.isEmpty()) {
            String msg = errors.stream().map(ValidationMessage::getMessage).collect(Collectors.joining(" | "));
            return Mono.error(new IllegalArgumentException(msg));
        }
        return Mono.just(json);
    }

    private Mono<JsonNode> repairOnce(
            GenerateQuizRequest req,
            Map<String, Object> schema,
            Map<String, Object> options,
            List<Message> originalMessages,
            JsonNode previousJson,
            String reason) {

        if (previousJson != null && req.getTypeCounts() != null && !req.getTypeCounts().isEmpty()) {
            Map<String, Integer> missing = missingByType(previousJson, req.getTypeCounts());
            if (!missing.isEmpty()) {
                return generateMissingQuestions(missing, req, schema, options, originalMessages, previousJson)
                        .map(json -> trimToTypeCounts(json, req)) // ensure trim before validation
                        .flatMap(merged -> validateSchema(merged, schema));
            }
        }

        List<Message> repairMessages = new ArrayList<>(originalMessages);
        repairMessages.add(new Message("user",
                "Previous output did not satisfy the schema or constraints (" + reason
                        + "). Regenerate strictly. Return JSON only."));

        ChatRequest repairReq = new ChatRequest(MODEL, repairMessages, schema, options, false, "30m");

        return callOllama(repairReq, req)
                .flatMap(this::parseEnvelopeToContent)
                .map(json -> normalizeAllQuestions(json, req))
                .map(json -> coerceTrueFalseIfPossible(json, def(req.getEnforceTrueFalse(), true)))
                .map(json -> trimToTypeCounts(json, req))
                .flatMap(json -> validateSchema(json, schema));
    }

    private Mono<JsonNode> generateMissingQuestions(Map<String, Integer> missingCounts,
            GenerateQuizRequest req,
            Map<String, Object> schema,
            Map<String, Object> options,
            List<Message> baseMessages,
            JsonNode existingJson) {
        // If nothing is missing, just trim any extras and return
        if (missingCounts.isEmpty()) {
            return Mono.just(trimToTypeCounts(existingJson, req));
        }

        // Build targeted prompt for missing types
        StringBuilder sb = new StringBuilder();
        sb.append("Generate ONLY the missing quiz questions as JSON {\"questions\": [...] }.\n");
        sb.append("Do NOT repeat or modify existing questions. Use the same topic/difficulty.\n");
        missingCounts.forEach((type, count) -> sb.append("- ").append(type).append(": ").append(count).append("\n"));
        sb.append("Follow the provided JSON Schema exactly. Return JSON only.");

        List<Message> messages = new ArrayList<>(baseMessages);
        messages.add(new Message("user", sb.toString()));

        ChatRequest chatRequest = new ChatRequest(MODEL, messages, schema, options, false, "10m");

        return callOllama(chatRequest, req)
                .flatMap(this::parseEnvelopeToContent)
                .map(newPayload -> {
                    // Merge new questions into existing
                    ArrayNode existing = (ArrayNode) existingJson.withArray("questions");
                    ArrayNode incoming = (ArrayNode) newPayload.withArray("questions");
                    incoming.forEach(existing::add);
                    return existingJson;
                })
                .map(json -> normalizeAllQuestions(json, req))
                .map(json -> coerceTrueFalseIfPossible(json, def(req.getEnforceTrueFalse(), true)))
                .map(json -> trimToTypeCounts(json, req)); // ✅ Always trim after merge
    }

    private Map<String, Integer> missingByType(JsonNode root, Map<String, Integer> expected) {
        Map<String, Long> actual = StreamSupport.stream(root.withArray("questions").spliterator(), false)
                .collect(Collectors.groupingBy(q -> text(q, "questionType"), Collectors.counting()));

        Map<String, Integer> missing = new LinkedHashMap<>();
        expected.forEach((type, exp) -> {
            long got = actual.getOrDefault(type, 0L);
            if (got < exp)
                missing.put(type, exp - (int) got);
        });
        return missing;
    }

    // ====== New helper to trim extras before validation ======
    private JsonNode trimToTypeCounts(JsonNode root, GenerateQuizRequest req) {
        if (root == null || !root.has("questions") || !root.get("questions").isArray()) {
            return root;
        }
        ArrayNode arr = (ArrayNode) root.get("questions");

        if (req.getTypeCounts() != null && !req.getTypeCounts().isEmpty()) {
            Map<String, List<Integer>> groupedIndexes = new HashMap<>();
            for (int idx = 0; idx < arr.size(); idx++) {
                String qType = text(arr.get(idx), "questionType");
                groupedIndexes.computeIfAbsent(qType, k -> new ArrayList<>()).add(idx);
            }
            for (Map.Entry<String, Integer> entry : req.getTypeCounts().entrySet()) {
                String type = entry.getKey();
                int expected = entry.getValue();
                List<Integer> indexes = groupedIndexes.getOrDefault(type, List.of());
                if (indexes.size() > expected) {
                    for (int j = indexes.size() - 1; j >= expected; j--) {
                        arr.remove(indexes.get(j).intValue());
                    }
                }
            }
            int effectiveCount = req.getTypeCounts().values().stream().mapToInt(Integer::intValue).sum();
            while (arr.size() > effectiveCount) {
                arr.remove(arr.size() - 1);
            }
        }
        return root;
    }

    // ====== Normalization, TF coercion, semantic validation, code snippet cleaning
    // ======
    // (Use the versions we already built earlier — unchanged except no
    // placeholders)

    // ... include normalizeAllQuestions, coerceTrueFalseIfPossible,
    // normalizeTfOptions, normalizeTfAnswer,
    // semanticValidation, normalizeCodeSnippets, buildMessages, def(), text(),
    // toList(), stripCodeFences(), unescapeHtmlMinimal(), mapToDtoList()

    // ===================== Normalization & Validation Helpers
    // =====================

    private JsonNode normalizeAllQuestions(JsonNode root, GenerateQuizRequest req) {
        if (root == null || !root.has("questions") || !root.get("questions").isArray()) {
            return root;
        }

        ArrayNode arr = (ArrayNode) root.get("questions");
        int mcqMin = def(req.getMcqMinOptions(), 4);
        int mcqMax = def(req.getMcqMaxOptions(), 4);
        boolean enforceTF = def(req.getEnforceTrueFalse(), true);

        for (int i = 0; i < arr.size(); i++) {
            JsonNode node = arr.get(i);
            if (!(node instanceof ObjectNode))
                continue;
            ObjectNode q = (ObjectNode) node;

            String type = text(q, "questionType").trim().toUpperCase(Locale.ROOT);
            q.put("questionType", type);

            // Clean options (trim, drop empties, dedupe)
            List<String> options = new ArrayList<>();
            for (String s : toList(q.get("options"))) {
                if (s != null) {
                    String t = s.trim();
                    if (!t.isEmpty() && options.stream().noneMatch(existing -> existing.equalsIgnoreCase(t))) {
                        options.add(t);
                    }
                }
            }

            // Per-type options policies (no placeholders/padding here)
            if ("TRUE_FALSE".equals(type) && enforceTF) {
                options = List.of("True", "False");
            } else if ("FILL_BLANK".equals(type)) {
                options = List.of();
            } else if ("MCQ".equals(type)) {
                if (options.size() > mcqMax)
                    options = new ArrayList<>(options.subList(0, mcqMax));
            }

            ArrayNode optNode = q.putArray("options");
            options.forEach(optNode::add);

            // Align correctAnswer
            String ca = text(q, "correctAnswer").trim();
            if ("TRUE_FALSE".equals(type) && enforceTF) {
                q.put("correctAnswer", normalizeTfAnswer(ca) != null ? normalizeTfAnswer(ca) : "True");
            } else if ("FILL_BLANK".equals(type)) {
                q.put("correctAnswer", ca);
            } else {
                if (!options.isEmpty()) {
                    String aligned = options.stream()
                            .filter(opt -> opt.equalsIgnoreCase(ca))
                            .findFirst()
                            .orElse(options.get(0));
                    q.put("correctAnswer", aligned);
                } else {
                    q.put("correctAnswer", ca);
                }
            }

            // Tighten text/explanation minimally
            String qt = text(q, "questionText").trim();
            if (qt.length() < 10)
                q.put("questionText", qt);

            String exp = text(q, "explanation").trim();
            if (exp.length() < 10)
                q.put("explanation", exp);
        }

        return root;
    }

    private JsonNode coerceTrueFalseIfPossible(JsonNode root, boolean enforceTF) {
        if (!enforceTF)
            return root;
        JsonNode questions = root.path("questions");
        if (questions == null || !questions.isArray())
            return root;

        for (JsonNode q : questions) {
            if (!"TRUE_FALSE".equals(text(q, "questionType")))
                continue;

            ObjectNode obj = (ObjectNode) q;

            // Normalize options
            List<String> opts = toList(q.get("options"));
            List<String> norm = null;
            if (!opts.equals(List.of("True", "False"))) {
                norm = normalizeTfOptions(opts);
                if (norm == null) {
                    norm = List.of("True", "False");
                }
                ArrayNode arr = obj.withArray("options");
                arr.removeAll();
                for (String s : norm)
                    arr.add(s);
            }

            // Normalize answer
            String ca = text(q, "correctAnswer");
            String nca = normalizeTfAnswer(ca);
            if (nca == null) {
                nca = "True";
            }
            obj.put("correctAnswer", nca);
        }
        return root;
    }

    private List<String> normalizeTfOptions(List<String> opts) {
        if (opts == null || opts.isEmpty())
            return null;
        List<String> lc = new ArrayList<>();
        for (String s : opts)
            lc.add(s == null ? "" : s.trim().toLowerCase());

        if (lc.equals(List.of("true", "false")) || lc.equals(List.of("false", "true")))
            return List.of("True", "False");
        if (lc.equals(List.of("yes", "no")) || lc.equals(List.of("no", "yes")))
            return List.of("True", "False");
        if (lc.equals(List.of("y", "n")) || lc.equals(List.of("n", "y")))
            return List.of("True", "False");
        if (lc.equals(List.of("t", "f")) || lc.equals(List.of("f", "t")))
            return List.of("True", "False");
        if (lc.equals(List.of("1", "0")) || lc.equals(List.of("0", "1")))
            return List.of("True", "False");
        if (lc.size() == 2 && isTruthish(lc.get(0)) && isFalsish(lc.get(1)))
            return List.of("True", "False");
        return null;
    }

    private boolean isTruthish(String s) {
        return List.of("true", "yes", "y", "t", "1").contains(s);
    }

    private boolean isFalsish(String s) {
        return List.of("false", "no", "n", "f", "0").contains(s);
    }

    private String normalizeTfAnswer(String s) {
        if (s == null)
            return null;
        String t = s.trim().toLowerCase();
        if (List.of("true", "yes", "y", "t", "1").contains(t))
            return "True";
        if (List.of("false", "no", "n", "f", "0").contains(t))
            return "False";
        return null;
    }

    private void semanticValidation(JsonNode root, GenerateQuizRequest req) {
        ArrayNode arr = root.withArray("questions");

        if (req.getTypeCounts() != null && !req.getTypeCounts().isEmpty()) {
            Map<String, Long> actual = StreamSupport.stream(arr.spliterator(), false)
                    .collect(Collectors.groupingBy(q -> text(q, "questionType"), Collectors.counting()));

            for (Map.Entry<String, Integer> e : req.getTypeCounts().entrySet()) {
                long got = actual.getOrDefault(e.getKey(), 0L);
                if (got != e.getValue()) {
                    throw new IllegalArgumentException(
                            "Expected " + e.getValue() + " of " + e.getKey() + " but got " + got);
                }
            }
        }

        Set<String> allowed = new HashSet<>(req.getTypes());
        for (JsonNode q : arr) {
            String t = text(q, "questionType");
            if (!allowed.contains(t)) {
                throw new IllegalArgumentException("Disallowed type present: " + t);
            }
        }
    }

    private void normalizeCodeSnippets(JsonNode root, boolean includeCodeSnippet) {
        ArrayNode arr = root.withArray("questions");
        for (JsonNode q : arr) {
            ObjectNode obj = (ObjectNode) q;
            if (!includeCodeSnippet) {
                obj.put("codeSnippet", "");
                continue;
            }
            if (q.has("codeSnippet") && q.get("codeSnippet").isTextual()) {
                String raw = q.get("codeSnippet").asText();
                String cleaned = unescapeHtmlMinimal(stripCodeFences(raw));
                obj.put("codeSnippet", cleaned);
            }
        }
    }

    // ===================== Prompt Building =====================

    private List<Message> buildMessages(GenerateQuizRequest req) {
        String codeRule = def(req.getIncludeCodeSnippet(), true)
                ? "Include a codeSnippet string with raw code (no HTML entities)."
                : "Set codeSnippet to an empty string (\"\"). Do not include any code.";

        int effectiveCount = (req.getTypeCounts() != null && !req.getTypeCounts().isEmpty())
                ? req.getTypeCounts().values().stream().mapToInt(Integer::intValue).sum()
                : Math.max(req.getCount(), 1);

        String system = """
                You are a precise quiz generator.
                Return ONLY valid JSON matching the JSON Schema provided in the 'format' parameter.
                No markdown, no text outside JSON.
                Rules:
                - Question count must be exactly %d.
                - Allowed question types: %s.
                - For MCQ: provide %d-%d textual options (no labels like A/B/C); correctAnswer must match one option exactly.
                - For TRUE_FALSE: options must be ["True","False"], correctAnswer must be "True" or "False".
                - Keep explanations concise (<= 80 words). Do not invent irrelevant concepts.
                - %s
                """
                .formatted(
                        effectiveCount,
                        String.join(", ", req.getTypes()),
                        def(req.getMcqMinOptions(), 4),
                        def(req.getMcqMaxOptions(), 4),
                        codeRule);

        String user;
        if (req.getTypeCounts() != null && !req.getTypeCounts().isEmpty()) {
            String breakdown = req.getTypeCounts().entrySet().stream()
                    .map(e -> e.getValue() + " " + e.getKey())
                    .collect(Collectors.joining(", "));
            user = "Generate exactly " + effectiveCount + " questions: " + breakdown +
                    " about: " + req.getPrompt() + ". Difficulty: " + req.getDifficulty() + ".";
        } else if (req.getTypes().size() == 1) {
            user = "Generate exactly " + effectiveCount + " " + req.getTypes().get(0) +
                    " questions about: " + req.getPrompt() + ". Difficulty: " + req.getDifficulty() + ".";
        } else {
            user = "Generate exactly " + effectiveCount + " questions (mix of " +
                    String.join(" and ", req.getTypes()) + ") about: " + req.getPrompt() +
                    ". Difficulty: " + req.getDifficulty() + ".";
        }

        return List.of(new Message("system", system), new Message("user", user));
    }

    // ===================== General helpers =====================

    private int def(Integer val, int d) {
        return val == null ? d : val;
    }

    private boolean def(Boolean val, boolean d) {
        return val == null ? d : val;
    }

    private String text(JsonNode node, String field) {
        JsonNode n = node.get(field);
        return (n == null || n.isNull()) ? "" : n.asText();
    }

    private List<String> toList(JsonNode node) {
        if (node == null || !node.isArray())
            return Collections.emptyList();
        List<String> list = new ArrayList<>();
        for (JsonNode n : node)
            list.add(n.asText());
        return list;
    }

    private String stripCodeFences(String s) {
        if (s == null)
            return "";
        String trimmed = s.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```[a-zA-Z]*\\s*", "");
            trimmed = trimmed.replaceFirst("```\\s*$", "");
        }
        return trimmed.trim();
    }

    private String unescapeHtmlMinimal(String s) {
        if (s == null)
            return "";
        return s.replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'");
    }

    private List<GeneratedQuestionDto> mapToDtoList(JsonNode root) {
        JsonNode arr = root.get("questions");
        List<GeneratedQuestionDto> list = new ArrayList<>();
        for (JsonNode q : arr) {
            List<String> options = toList(q.get("options"));
            list.add(GeneratedQuestionDto.builder()
                    .questionType(text(q, "questionType"))
                    .questionText(text(q, "questionText"))
                    .options(options)
                    .correctAnswer(text(q, "correctAnswer"))
                    .explanation(text(q, "explanation"))
                    .codeSnippet(text(q, "codeSnippet"))
                    .build());
        }
        return list;
    }
}
