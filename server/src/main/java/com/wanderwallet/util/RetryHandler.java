package com.wanderwallet.util;

import com.wanderwallet.exception.AiModelDecommissionedException;
import com.wanderwallet.exception.AiRateLimitException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handles retry logic for AI API calls with exponential backoff.
 */
public class RetryHandler {

    private static final Logger log = LoggerFactory.getLogger(RetryHandler.class);

    public static final int MAX_RETRIES = 3;
    public static final long RETRY_DELAY_MS = 10000; // 10 seconds

    /**
     * Execute an AI API call with automatic retry logic.
     *
     * @param callableFn The function to execute (should return a string response)
     * @return The response from the API call
     * @throws AiRateLimitException if rate limited after all retries
     * @throws AiModelDecommissionedException if model is decommissioned
     */
    public static String executeWithRetry(ApiCall callableFn) throws Exception {
        Exception lastException = null;

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                String response = callableFn.execute();
                if (response != null && !response.isEmpty()) {
                    return response;
                }
                throw new RuntimeException("Empty response from AI API");

            } catch (Exception e) {
                lastException = e;

                // Don't retry on model decommissioned errors
                if (e instanceof AiModelDecommissionedException) {
                    throw e;
                }

                // Check if it's a rate limit error
                String msg = e.getMessage() != null ? e.getMessage() : "";
                boolean isRateLimit = (e instanceof AiRateLimitException) ||
                                     msg.contains("429") ||
                                     msg.contains("RATE_LIMIT") ||
                                     msg.contains("RESOURCE_EXHAUSTED");

                if (isRateLimit && attempt < MAX_RETRIES) {
                    log.warn("AI API rate limited. Waiting {}ms before retry (attempt {}/{})",
                            RETRY_DELAY_MS, attempt, MAX_RETRIES);
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Retry interrupted", ie);
                    }
                } else if (!isRateLimit) {
                    // Non-rate-limit error, fail immediately
                    throw e;
                }
            }
        }

        throw new AiRateLimitException("AI API still rate-limited after " + MAX_RETRIES +
                " retries. Please wait a minute and try again.", lastException);
    }

    /**
     * Functional interface for API call execution.
     */
    @FunctionalInterface
    public interface ApiCall {
        String execute() throws Exception;
    }
}

