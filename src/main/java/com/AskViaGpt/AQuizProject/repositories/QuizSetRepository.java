package com.AskViaGpt.AQuizProject.repositories;

import com.AskViaGpt.AQuizProject.entities.QuizSet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizSetRepository extends JpaRepository<QuizSet, String> {
}
