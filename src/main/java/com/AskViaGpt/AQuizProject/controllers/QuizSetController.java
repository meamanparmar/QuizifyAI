
// package com.AskViaGpt.AQuizProject.controllers;

// import com.AskViaGpt.AQuizProject.services.QuizSetService;

// import java.util.List;
// import java.util.Map;

// import org.springframework.web.bind.annotation.*;

// import com.AskViaGpt.AQuizProject.dto.GeneratedQuestionDto;

// import reactor.core.publisher.Mono;

// @CrossOrigin(origins = "http://localhost:4200", allowedHeaders = "*", methods = { RequestMethod.POST,
//         RequestMethod.OPTIONS }, allowCredentials = "true")
// @RestController
// @RequestMapping("/api/quiz")

// public class QuizSetController {

//     private final QuizSetService quizSetService;

//     public QuizSetController(QuizSetService quizSetService) {
//         this.quizSetService = quizSetService;
//     }

//     @PostMapping("/generate")
//     public Mono<String> generateQuiz(@RequestBody Map<String, String> request) {
//         String prompt = request.get("prompt");
//         return quizSetService.generateQuiz(prompt);
//     }

//     @PostMapping("/generate-dto")
//     public Mono<List<GeneratedQuestionDto>> generateQuizDto(@RequestBody Map<String, String> request) {
//         String prompt = request.get("prompt");
//         return quizSetService.generateQuizAsDto(prompt);
//     }
// }

// QuizSetController.java
package com.AskViaGpt.AQuizProject.controllers;

import com.AskViaGpt.AQuizProject.dto.GenerateQuizRequest;
import com.AskViaGpt.AQuizProject.dto.GeneratedQuestionDto;
import com.AskViaGpt.AQuizProject.services.QuizSetService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@CrossOrigin(origins = "http://localhost:4200", allowedHeaders = "*", methods = { RequestMethod.POST,
        RequestMethod.OPTIONS }, allowCredentials = "true")
@RestController
@RequestMapping("/api/quiz")
@RequiredArgsConstructor
public class QuizSetController {

    private final QuizSetService quizSetService;

    // Keeps your legacy shape (string json)
    @PostMapping("/generate")
    public Mono<String> generateQuiz(@RequestBody Map<String, String> request) {
        String prompt = request.get("prompt");
        return quizSetService.generateQuiz(prompt);
    }

    // The better typed endpoint
    @PostMapping("/generate-dto")
    public Mono<List<GeneratedQuestionDto>> generateQuizDto(@RequestBody Map<String, String> request) {
        String prompt = request.get("prompt");
        return quizSetService.generateQuizAsDto(prompt);
    }

    // Strongly typed + persisted version (optional)
    @PostMapping("/generate-and-save")
    public Mono<String> generateAndSave(@Valid @RequestBody GenerateQuizRequest req) {
        return quizSetService.generateJson(req) // ✅ use the new public helper
                .map(json -> {
                    // parse to DTOs using the new helper
                    java.util.List<GeneratedQuestionDto> dtos = quizSetService.mapToDtoListFromString(json);
                    // save quiz set with raw JSON + DTOs
                    quizSetService.saveQuizSet(req.getPrompt(), dtos, json, req.getDifficulty());
                    return json; // return raw JSON (or return the list if you prefer)
                });
    }

    // controllers/QuizSetController.java (new endpoint)
    @PostMapping("/generate-flex")
    public Mono<Map<String, Object>> generateFlexible(@RequestBody @Valid GenerateQuizRequest req) {
        return quizSetService.generateDynamic(req)
                .map(list -> Map.of("questions", list));
    }

    // Optional: streaming endpoint (SSE) for instant feedback (returns plain text
    // chunks)
    @PostMapping(path = "/generate-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> generateStream(@RequestBody Map<String, String> request) {
        // For strict JSON we used stream=false; streaming here is illustrative for UX
        // on other endpoints.
        // You can later adjust to stream tokens and buffer into JSON if needed.
        return Flux.just("Streaming is enabled; for quiz JSON we await full object.");
    }
}
