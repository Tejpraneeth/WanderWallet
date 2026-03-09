package com.wanderwallet.controller;

import com.wanderwallet.dto.TripRequest;
import com.wanderwallet.model.ItineraryData;
import com.wanderwallet.model.Trip;
import com.wanderwallet.model.User;
import com.wanderwallet.repository.TripRepository;
import com.wanderwallet.repository.UserRepository;
import com.wanderwallet.service.AiTravelPlannerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Trip management controller.
 * Handles creating (via AI), listing, fetching, and deleting trips.
 *
 * Data Flow:
 *   Frontend TripGenerator -> POST /api/trips -> AiTravelPlannerService -> MongoDB -> Frontend Dashboard
 */
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final AiTravelPlannerService aiTravelPlannerService;

    public TripController(TripRepository tripRepository,
                          UserRepository userRepository,
                          AiTravelPlannerService aiTravelPlannerService) {
        this.tripRepository = tripRepository;
        this.userRepository = userRepository;
        this.aiTravelPlannerService = aiTravelPlannerService;
    }

    /**
     * Create a new trip by invoking the AI planner, then saving the result to MongoDB.
     * The AI generates a complete itinerary with budget breakdown and timeline.
     */
    @PostMapping
    public ResponseEntity<?> createTrip(@RequestBody TripRequest request,
                                        @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // Resolve the authenticated user's ID from MongoDB
            User user = userRepository.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Call the AI service to generate the itinerary
            ItineraryData itineraryData = aiTravelPlannerService.generateTrip(
                    request.getDestination(),
                    request.getDays(),
                    request.getBudget()
            );

            // Build and save the Trip document
            Trip trip = new Trip();
            trip.setUserId(user.getId());
            trip.setDestination(request.getDestination());
            trip.setTotalBudget(request.getBudget());
            trip.setDays(request.getDays());
            trip.setItineraryData(itineraryData);

            Trip savedTrip = tripRepository.save(trip);
            return ResponseEntity.status(HttpStatus.CREATED).body(savedTrip);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get all trips belonging to the authenticated user.
     */
    @GetMapping
    public ResponseEntity<List<Trip>> getUserTrips(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Trip> trips = tripRepository.findByUserId(user.getId());
        return ResponseEntity.ok(trips);
    }

    /**
     * Get a single trip by ID (only if it belongs to the authenticated user).
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getTripById(@PathVariable String id,
                                         @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        return tripRepository.findByIdAndUserId(id, user.getId())
                .map(trip -> ResponseEntity.ok((Object) trip))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Delete a trip by ID (only if it belongs to the authenticated user).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTrip(@PathVariable String id,
                                        @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        return tripRepository.findByIdAndUserId(id, user.getId())
                .map(trip -> {
                    tripRepository.delete(trip);
                    return ResponseEntity.ok(Map.of("message", "Trip deleted successfully", "tripId", id));
                })
                .orElse(ResponseEntity.status(404).body(Map.of("error", "Trip not found")));
    }

    /**
     * Edit an existing trip by regenerating the itinerary with new parameters.
     * Updates destination, days, budget, and regenerates the AI-powered itinerary.
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> editTrip(@PathVariable String id,
                                      @RequestBody TripRequest request,
                                      @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // Resolve the authenticated user's ID from MongoDB
            User user = userRepository.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Find the trip belonging to this user
            Optional<Trip> tripOptional = tripRepository.findByIdAndUserId(id, user.getId());

            if (tripOptional.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "Trip not found"));
            }

            Trip existingTrip = tripOptional.get();

            try {
                // Call the AI service to regenerate the itinerary with new parameters
                ItineraryData updatedItinerary = aiTravelPlannerService.generateTrip(
                        request.getDestination(),
                        request.getDays(),
                        request.getBudget()
                );

                // Update the trip with new values
                existingTrip.setDestination(request.getDestination());
                existingTrip.setTotalBudget(request.getBudget());
                existingTrip.setDays(request.getDays());
                existingTrip.setItineraryData(updatedItinerary);

                Trip updatedTrip = tripRepository.save(existingTrip);
                return ResponseEntity.ok(updatedTrip);
            } catch (Exception innerException) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", innerException.getMessage()));
            }

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
