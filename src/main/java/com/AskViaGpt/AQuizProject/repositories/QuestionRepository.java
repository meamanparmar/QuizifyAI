package com.AskViaGpt.AQuizProject.repositories;

import com.AskViaGpt.AQuizProject.entities.Question;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository extends JpaRepository<Question, String> {
}
