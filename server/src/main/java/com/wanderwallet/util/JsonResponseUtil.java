package com.wanderwallet.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility for cleaning and processing JSON responses from AI APIs.
 */
public class JsonResponseUtil {

    private static final Logger log = LoggerFactory.getLogger(JsonResponseUtil.class);

    /**
     * Remove markdown code fences and extra whitespace from AI response.
     *
     * @param raw The raw response from AI API
     * @return Cleaned JSON string ready for parsing
     */
    public static String cleanJsonResponse(String raw) {
        String cleaned = raw.trim();

        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }

        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }

        return cleaned.trim();
    }

    /**
     * Escape special characters for safe JSON string embedding.
     *
     * @param text The text to escape
     * @return Escaped text safe for JSON
     */
    public static String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}

