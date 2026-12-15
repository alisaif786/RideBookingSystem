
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

@Service
@Slf4j
@RequiredArgsConstructor
public class MatchingService {

    private final LocationServiceClient locationServiceClient;

    private final KafkaTemplate<String, RideMatchedEvent> kafkaTemplate;

    private final DriverReservationService driverReservationService;

    private static final String RIDE_MATCHED_EVENT_TOPIC =
            "ride.matched";

    private static final double DEFAULT_SEARCH_RADIUS_KM = 5.0;


    /**
     * Main ride matching algorithm.
     *
     * 1. Fetch nearby drivers...
     * 2. Calculate driver scores..
     * 3-> Sort drivers by score.
     * 4. Atomically reserve a driver in Redis.
     * 5. Publish RideMatchedEvent.
     */
    public void matchedDriverForRide(RideRequestedEvent event) {

        log.info("Starting driver matching for ride: {}",
                event.getRideId());

        // Step 1: Fetch nearby drivers
        List<NearByDriverResponse> nearByDrivers =
                locationServiceClient.getNearByDrivers(
                        event.getPickupLatitude(),
                        event.getPickupLongitude(),
                        DEFAULT_SEARCH_RADIUS_KM
                );

        if (nearByDrivers == null || nearByDrivers.isEmpty()) {
            log.warn("No drivers found near ride: {}",
                    event.getRideId());
            return;
        }

        // Step 2: Sort drivers by matching score
        List<NearByDriverResponse> sortedDrivers =
                nearByDrivers.stream()
                        .sorted(
                                Comparator.comparingDouble(
                                        this::calculateDriverScore
                                ).reversed()
                        )
                        .toList();

        // Step 3: Reserve the best available driver using Redis
        NearByDriverResponse assignedDriver = null;

        for (NearByDriverResponse driver : sortedDrivers) {

            boolean reserved = driverReservationService.reserveDriver(
                    driver.getDriverId(),
                    event.getRideId()
            );

            if (reserved) {
                assignedDriver = driver;
                break;
            }

            log.info("Driver {} is already reserved",
                    driver.getDriverId());
        }

        if (assignedDriver == null) {
            log.warn("No available driver could be reserved for ride: {}",
                    event.getRideId());
            return;
        }

        log.info("Driver {} successfully reserved for ride {}",
                assignedDriver.getDriverId(),
                event.getRideId());

        // Step 4: Create matching event
        RideMatchedEvent matchedEvent = new RideMatchedEvent(
                event.getRideId(),
                event.getRiderId(),
                assignedDriver.getDriverId(),
                assignedDriver.getLatitude(),
                assignedDriver.getLongitude(),
                assignedDriver.getDistanceInKm()
        );


       // Step 5: Publish event to Kafka
       // Capture values for use inside the callback...
        String reservedDriverId = assignedDriver.getDriverId();
        String rideId = event.getRideId();

        try {
            kafkaTemplate.send(
                    RIDE_MATCHED_EVENT_TOPIC,
                    rideId,
                    matchedEvent
            ).whenComplete((result, exception) -> {

                if (exception != null) {

                    log.error(
                            "Failed to publish RideMatchedEvent for ride {}",
                            rideId,
                            exception
                    );

                    releaseDriver(reservedDriverId, rideId);

                } else {

                    log.info(
                            "RideMatchedEvent successfully published for ride {}. Partition: {}, Offset: {}",
                            rideId,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                }
            });

        } catch (RuntimeException exception) {

            // Handles an immediate failure before the future is returned
            log.error(
                    "Kafka send could not be initiated for ride {}",
                    rideId,
                    exception
            );

            releaseDriver(reservedDriverId, rideId);

            throw exception;
        }

    }


    /**
     * Release driver only if the reservation belongs
     * to the specified ridee...
     */
    public void releaseDriver(String driverId, String rideId) {

        boolean released =
                driverReservationService.releaseDriver(driverId, rideId);

        if (released) {
            log.info("Driver {} released from ride {}",
                    driverId, rideId);
        } else {
            log.warn("Could not release driver {} for ride {}. "
                            + "Reservation may belong to another ride.",
                    driverId, rideId);
        }
    }


    /**
     * Driver scoring:
     * 70% distance
     * 30% rating (currently simulated)
     * means random rating..
     */
    private double calculateDriverScore(NearByDriverResponse driver) {

        double distanceWeight = 0.7;
        double ratingWeight = 0.3;

        double distanceScore =
                1.0 / (driver.getDistanceInKm() + 0.1);

        // tmporary simulated ratings..
        double simulatedRating = 4.0 + Math.random();

        return (distanceScore * distanceWeight)
                + (simulatedRating * ratingWeight);
    }
}
