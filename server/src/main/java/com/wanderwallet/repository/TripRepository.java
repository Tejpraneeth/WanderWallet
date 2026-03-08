package com.wanderwallet.repository;

import com.wanderwallet.model.Trip;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * MongoDB repository for Trip documents.
 */
public interface TripRepository extends MongoRepository<Trip, String> {

    List<Trip> findByUserId(String userId);

    Optional<Trip> findByIdAndUserId(String id, String userId);

    void deleteByIdAndUserId(String id, String userId);
}
