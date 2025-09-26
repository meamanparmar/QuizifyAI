// package com.AskViaGpt.AQuizProject.entities;


// import jakarta.persistence.*;
// import java.time.Instant;
// import java.util.UUID;

// import com.fasterxml.jackson.annotation.JsonBackReference;

// @Entity
// @Table(name = "question")
// public class Question {

//     @Id
//     @Column(name = "id", length = 36)
//     private String id;

//     // FK -> quiz_set.id (column name quiz_set_id)
//     @ManyToOne(fetch = FetchType.LAZY)
//     @JoinColumn(name = "quiz_set_id", nullable = false)
//     @JsonBackReference
//     private QuizSet quizSet;

//     @Column(name = "position")
//     private Integer position;

//     // MCQ, CODE, FILL_BLANK, TRUE_FALSE, PATTERN
//     @Enumerated(EnumType.STRING)
//     @Column(name = "type", length = 20)
//     private QuestionType type;

//     @Column(name = "text", columnDefinition = "LONGTEXT", nullable = false)
//     private String text;

//     // JSON for MCQ/TRUE_FALSE, nullable for other question types.
//     // If MySQL JSON not supported in your environment, change columnDefinition to LONGTEXT and store JSON string.
//     @Column(name = "options", columnDefinition = "JSON")
//     private String options;

//     // correct answer stored server-side (string or JSON depending on type)
//     @Column(name = "correct_answer", columnDefinition = "LONGTEXT")
//     private String correctAnswer;

//     @Column(name = "explanation", columnDefinition = "LONGTEXT")
//     private String explanation;

//     // separate store for code snippet (if question has code)
//     @Column(name = "code_snippet", columnDefinition = "LONGTEXT")
//     private String codeSnippet;

//     // optional difficulty field (not in your initial list but safe as nullable) — remove if you want strict match
//     @Column(name = "difficulty", length = 10)
//     private String difficulty;

//     @Column(name = "created_at", nullable = false)
//     private Instant createdAt;

//     public Question() {}

//     @PrePersist
//     public void prePersist() {
//         if (this.id == null) this.id = UUID.randomUUID().toString();
//         if (this.createdAt == null) this.createdAt = Instant.now();
//     }

//     public String getId() {
//         return id;
//     }

//     public void setId(String id) {
//         this.id = id;
//     }

//     public QuizSet getQuizSet() {
//         return quizSet;
//     }

//     public void setQuizSet(QuizSet quizSet) {
//         this.quizSet = quizSet;
//     }

//     public Integer getPosition() {
//         return position;
//     }

//     public void setPosition(Integer position) {
//         this.position = position;
//     }

//     public QuestionType getType() {
//         return type;
//     }

//     public void setType(QuestionType type) {
//         this.type = type;
//     }

//     public String getText() {
//         return text;
//     }

//     public void setText(String text) {
//         this.text = text;
//     }

//     public String getOptions() {
//         return options;
//     }

//     public void setOptions(String options) {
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

//     public String getCodeSnippet() {
//         return codeSnippet;
//     }

//     public void setCodeSnippet(String codeSnippet) {
//         this.codeSnippet = codeSnippet;
//     }

//     public String getDifficulty() {
//         return difficulty;
//     }

//     public void setDifficulty(String difficulty) {
//         this.difficulty = difficulty;
//     }

//     public Instant getCreatedAt() {
//         return createdAt;
//     }

//     public void setCreatedAt(Instant createdAt) {
//         this.createdAt = createdAt;
//     }

//     // ---- getters & setters (add them in file) ----
// }


// Question.java
package com.AskViaGpt.AQuizProject.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(name = "question")
@Getter @Setter
@NoArgsConstructor
public class Question {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_set_id", nullable = false)
    @JsonBackReference
    private QuizSet quizSet;

    @Column(name = "position")
    private Integer position;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 20)
    private QuestionType type;

    @Column(name = "text", columnDefinition = "LONGTEXT", nullable = false)
    private String text;

    // Store JSON for options; fallback to LONGTEXT if JSON not supported
    @Column(name = "options", columnDefinition = "JSON")
    private String options;

    @Column(name = "correct_answer", columnDefinition = "LONGTEXT")
    private String correctAnswer;

    @Column(name = "explanation", columnDefinition = "LONGTEXT")
    private String explanation;

    @Column(name = "code_snippet", columnDefinition = "LONGTEXT")
    private String codeSnippet;

    @Column(name = "difficulty", length = 10)
    private String difficulty;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        if (this.createdAt == null) this.createdAt = Instant.now();
    }
}
