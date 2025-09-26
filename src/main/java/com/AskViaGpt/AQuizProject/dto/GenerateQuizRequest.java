// // dto/GenerateQuizRequest.java
// package com.AskViaGpt.AQuizProject.dto;

// import jakarta.validation.constraints.Min;
// import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.NotNull;
// import java.util.List;
// import lombok.Data;

// @Data
// public class GenerateQuizRequest {

//     @NotBlank
//     private String prompt;

//     // Number of questions (dynamic)
//     @Min(1)
//     private int count = 10;

//     /**
//      * Allowed types for this request.
//      * Examples: ["MCQ"], ["TRUE_FALSE"], ["MCQ","TRUE_FALSE"]
//      * Valid values: MCQ, TRUE_FALSE, CODE, FILL_BLANK, PATTERN
//      */
//     @NotNull
//     private List<String> types = List.of("MCQ", "TRUE_FALSE");

//     // Optional difficulty hint
//     private String difficulty = "medium";

//     // Per-request MCQ options range (defaults typical for 4-option MCQ)
//     private Integer mcqMinOptions = 4;
//     private Integer mcqMaxOptions = 4;

//     // Whether to strictly force TRUE_FALSE options/answers
//     private Boolean enforceTrueFalse = true;

//     // Keep or omit code snippets
//     private Boolean includeCodeSnippet = true;
// }


package com.AskViaGpt.AQuizProject.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class GenerateQuizRequest {

    @NotBlank
    private String prompt;

    // Old style: total number of questions
    @Min(1)
    private int count = 10;

    /**
     * Old style: allowed types for this request.
     * Examples: ["MCQ"], ["TRUE_FALSE"], ["MCQ","TRUE_FALSE"]
     */
    @NotNull
    private List<String> types = List.of("MCQ", "TRUE_FALSE");

    /**
     * ✅ New style: exact counts per type (optional)
     * Example: {"MCQ": 1, "TRUE_FALSE": 2, "FILL_BLANK": 3}
     */
    private Map<String, Integer> typeCounts;

    /**
     * Difficulty level for the quiz.
     * Allowed: easy, medium, hard
     */
    @Pattern(regexp = "easy|medium|hard", flags = Pattern.Flag.CASE_INSENSITIVE,
             message = "Difficulty must be 'easy', 'medium', or 'hard'")
    private String difficulty = "easy";

    private Integer mcqMinOptions = 4;
    private Integer mcqMaxOptions = 4;
    private Boolean enforceTrueFalse = true;
    private Boolean includeCodeSnippet = true;
}
