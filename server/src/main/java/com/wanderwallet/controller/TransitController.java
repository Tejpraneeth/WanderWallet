package com.wanderwallet.controller;

import com.wanderwallet.model.TransitOption;
import com.wanderwallet.service.AiTransitAdvisorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Transit advisor controller.
 * Provides AI-generated transport options between two locations.
 *
 * Data Flow:
 *   Frontend TransitAdvisor -> GET /api/transit?origin=X&destination=Y -> AiTransitAdvisorService -> Frontend Cards
 */
@RestController
@RequestMapping("/api/transit")
public class TransitController {

    private final AiTransitAdvisorService aiTransitAdvisorService;

    public TransitController(AiTransitAdvisorService aiTransitAdvisorService) {
        this.aiTransitAdvisorService = aiTransitAdvisorService;
    }

    /**
     * Fetch AI-generated transit options from origin to destination.
     */
    @GetMapping
    public ResponseEntity<?> getTransitOptions(@RequestParam String origin,
                                               @RequestParam String destination) {
        try {
            List<TransitOption> options = aiTransitAdvisorService.getTransitOptions(origin, destination);
            return ResponseEntity.ok(options);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
