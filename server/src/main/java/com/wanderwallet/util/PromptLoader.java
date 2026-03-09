package com.wanderwallet.util;

import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Loads prompt templates from resource files.
 * Centralizes prompt management for better maintainability.
 */
@Component
public class PromptLoader {

    private static final Logger log = LoggerFactory.getLogger(PromptLoader.class);

    /**
     * Load a prompt template from the prompts folder.
     *
     * @param filename The name of the prompt file (e.g., "transit_advisor_prompt.txt")
     * @return The prompt template content
     */
    public String loadPrompt(String filename) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        getClass().getClassLoader().getResourceAsStream("prompts/" + filename),
                        StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString().trim();
        } catch (Exception e) {
            log.error("Failed to load prompt: {}", filename, e);
            throw new RuntimeException("Failed to load prompt: " + filename, e);
        }
    }
}

