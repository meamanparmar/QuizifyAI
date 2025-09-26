// package com.AskViaGpt.AQuizProject.entities;


// import jakarta.persistence.*;
// import java.time.Instant;
// import java.util.ArrayList;
// import java.util.List;
// import java.util.UUID;

// import com.fasterxml.jackson.annotation.JsonManagedReference;

// @Entity
// @Table(name = "quiz_set")
// public class QuizSet {

//     @Id
//     @Column(name = "id", length = 36)
//     private String id;

//     // store the exact prompt user submitted
//     @Column(name = "prompt", columnDefinition = "LONGTEXT", nullable = false)
//     private String prompt;

//     // optional short label
//     @Column(name = "title", length = 255)
//     private String title;

//     // PENDING / READY / ERROR
//     @Enumerated(EnumType.STRING)
//     @Column(name = "status", length = 20, nullable = false)
//     private Status status = Status.PENDING;

//     // raw GPT response for debugging / re-parsing
//     @Column(name = "raw_response", columnDefinition = "LONGTEXT")
//     private String rawResponse;

//     @Column(name = "created_at", nullable = false)
//     private Instant createdAt;

//     // relationship to questions. DB column in question table will be quiz_set_id
//     @OneToMany(mappedBy = "quizSet", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
//     @OrderBy("position ASC")
//     @JsonManagedReference
//     private List<Question> questions = new ArrayList<>();

//     // ---- Constructors / lifecycle helpers ----
//     public QuizSet() {}

//     public QuizSet(String prompt, String title) {
//         this.prompt = prompt;
//         this.title = title;
//     }

//     @PrePersist
//     public void prePersist() {
//         if (this.id == null) this.id = UUID.randomUUID().toString();
//         if (this.createdAt == null) this.createdAt = Instant.now();
//         if (this.status == null) this.status = Status.PENDING;
//     }

//     public String getId() {
//         return id;
//     }

//     public void setId(String id) {
//         this.id = id;
//     }

//     public String getPrompt() {
//         return prompt;
//     }

//     public void setPrompt(String prompt) {
//         this.prompt = prompt;
//     }

//     public String getTitle() {
//         return title;
//     }

//     public void setTitle(String title) {
//         this.title = title;
//     }

//     public Status getStatus() {
//         return status;
//     }

//     public void setStatus(Status status) {
//         this.status = status;
//     }

//     public String getRawResponse() {
//         return rawResponse;
//     }

//     public void setRawResponse(String rawResponse) {
//         this.rawResponse = rawResponse;
//     }

//     public Instant getCreatedAt() {
//         return createdAt;
//     }

//     public void setCreatedAt(Instant createdAt) {
//         this.createdAt = createdAt;
//     }

//     public List<Question> getQuestions() {
//         return questions;
//     }

//     public void setQuestions(List<Question> questions) {
//         this.questions = questions;
//     }

//     // ---- getters & setters (omitted here for brevity, add them in file) ----
//     // e.g. getId(), setId(...), getPrompt(), setPrompt(...) etc.
// }


// QuizSet.java
package com.AskViaGpt.AQuizProject.entities;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.*;

@Entity
@Table(name = "quiz_set")
@Getter @Setter
@NoArgsConstructor
public class QuizSet {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "prompt", columnDefinition = "LONGTEXT", nullable = false)
    private String prompt;

    @Column(name = "title", length = 255)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private Status status = Status.PENDING;

    @Column(name = "raw_response", columnDefinition = "LONGTEXT")
    private String rawResponse;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "quizSet", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("position ASC")
    @JsonManagedReference
    private List<Question> questions = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        if (this.createdAt == null) this.createdAt = Instant.now();
    }

    public void addQuestion(Question q) {
        q.setQuizSet(this);
        this.questions.add(q);
    }
}
