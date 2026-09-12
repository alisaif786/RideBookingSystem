package com.ridebook.matchingservice.service;

import com.ridebook.matchingservice.client.LocationServiceClient;
import com.ridebook.matchingservice.dto.NearByDriverResponse;
import com.ridebook.matchingservice.event.RideMatchedEvent;
import com.ridebook.matchingservice.event.RideRequestedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class MatchingService {

    private final LocationServiceClient locationServiceClient;

    private final KafkaTemplate<String, RideMatchedEvent> kafkaTemplate;

    private static final String RIDE_MATCHED_EVENT_TOPIC = "ride.matched";
    private static final double DEFAULT_SEARCH_RADIUS_KM = 5.0;

    // Drivers currently assigned to an active ride
    private final Set<String> busyDrivers = ConcurrentHashMap.newKeySet();

    /**
     * Main ride matching algorithm.
     *
     * Steps:
     * 1. Get nearby drivers from Location Service
     * 2. Remove drivers who are already busy
     * 3. Select the best available driver
     * 4. Mark driver as busy
     * 5. Publish RideMatchedEventttt
     */
    public void matchedDriverForRide(RideRequestedEvent event) {

        List<NearByDriverResponse> nearByDrivers =
                locationServiceClient.getNearByDrivers(
                        event.getPickupLatitude(),
                        event.getPickupLongitude(),
                        DEFAULT_SEARCH_RADIUS_KM
                );
        if (nearByDrivers.isEmpty()) {
            log.warn("No drivers found near for ride: {}", event.getRideId());
            return;
        }

        // Remove drivers already assigned to another active ride
        List<NearByDriverResponse> availableDrivers = nearByDrivers.stream()
                .filter(driver -> !busyDrivers.contains(driver.getDriverId()))
                .toList();

        if (availableDrivers.isEmpty()) {
            log.warn("No available drivers found for ride: {}", event.getRideId());
            return;
        }
        // Pick the best available driver
        Optional<NearByDriverResponse> bestDriver =
                findBestDriver(availableDrivers);

        if (bestDriver.isEmpty()) {
            log.warn("Could not find suitable driver for ride: {}",
                    event.getRideId());
            return;
        }

        NearByDriverResponse assignedDriver = bestDriver.get();
        // Mark driver as busy before publishing the event
        busyDrivers.add(assignedDriver.getDriverId());

        log.info(
                "Driver {} assigned to ride {} and marked BUSY",
                assignedDriver.getDriverId(),
                event.getRideId()
        );

        // Publish RideMatchedEvent
        RideMatchedEvent matchedEvent = new RideMatchedEvent(
                event.getRideId(),
                event.getRiderId(),
                assignedDriver.getDriverId(),
                assignedDriver.getLatitude(),
                assignedDriver.getLongitude(),
                assignedDriver.getDistanceInKm()
        );

        kafkaTemplate.send(
                RIDE_MATCHED_EVENT_TOPIC,
                event.getRideId(),
                matchedEvent
        );

        log.info(
                "RideMatchedEvent published for ride: {}",
                event.getRideId()
        );
    }

    /**
     * Releases a driver when his active ride is completed or cancelled.
     */
    public void releaseDriver(String driverId) {

        if (driverId == null || driverId.isBlank()) {
            return;
        }

        boolean released = busyDrivers.remove(driverId);

        if (released) {
            log.info("Driver {} marked AVAILABLE", driverId);
        } else {
            log.info(
                    "Driver {} was not present in busy driver list",
                    driverId
            );
        }
    }

    /**
     * Selects the best driver based on:
     * 70% distance
     * 30% rating
     */
    private Optional<NearByDriverResponse> findBestDriver(
            List<NearByDriverResponse> drivers
    ) {

        double distanceWeight = 0.7;
        double ratingWeight = 0.3;

        return drivers.stream()
                .max(Comparator.comparingDouble(driver -> {
                    // Higher score for closer driver
                    double distanceScore =
                            1.0 / (driver.getDistanceInKm() + 0.1);
                    // Simulated rating between 4.0 and 5.0
                    double simulatedRating =
                            4.0 + Math.random();

                    return (distanceScore * distanceWeight)
                            + (simulatedRating * ratingWeight);
                }));
    }
}
