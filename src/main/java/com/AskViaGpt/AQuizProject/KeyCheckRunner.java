package com.AskViaGpt.AQuizProject;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class KeyCheckRunner implements CommandLineRunner {

    @Value("${openai.api.key}")
    private String openAiApiKey;

    @Override
    public void run(String... args) {
        if (openAiApiKey == null || openAiApiKey.isEmpty()) {
            System.out.println("❌ OPENAI_API_KEY is missing in environment!");
        } else {
            System.out.println("✅ OPENAI_API_KEY detected: " 
                               + openAiApiKey.substring(0, 4) + "****");
        }
    }
}
