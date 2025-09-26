// package com.AskViaGpt.AQuizProject.dto;

// import java.util.List;

// public class GeneratedQuestionDto {
//     private String questionType;   // e.g., MCQ, Coding, True/False, Theory
//     private String questionText;
//     private List<String> options;  // A, B, C, D
//     private String correctAnswer;
//     private String explanation;

//     // Getters & Setters
//     public String getQuestionType() {
//         return questionType;
//     }
//     public void setQuestionType(String questionType) {
//         this.questionType = questionType;
//     }

//     public String getQuestionText() {
//         return questionText;
//     }
//     public void setQuestionText(String questionText) {
//         this.questionText = questionText;
//     }

//     public List<String> getOptions() {
//         return options;
//     }
//     public void setOptions(List<String> options) {
//         this.options = options;
//     }

//     public String getCorrectAnswer() {
//         return correctAnswer;
//     }
//     public void setCorrectAnswer(String correctAnswer) {
//         this.correctAnswer = correctAnswer;
//     }

//     public String getExplanation() {
//         return explanation;
//     }
//     public void setExplanation(String explanation) {
//         this.explanation = explanation;
//     }
// }


// GeneratedQuestionDto.java
package com.AskViaGpt.AQuizProject.dto;

import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GeneratedQuestionDto {
    @NotBlank
    private String questionType;   // MCQ, CODE, TRUE_FALSE, FILL_BLANK, PATTERN

    @NotBlank
    private String questionText;

    // Always present (can be empty for non-MCQ)
    @NotNull
    @Singular
    private List<String> options;

    @NotBlank
    private String correctAnswer;

    @NotBlank
    private String explanation;

    // optional for CODE/PATTERN; keep as empty string when not used
    @Builder.Default
    private String codeSnippet = "";
}
