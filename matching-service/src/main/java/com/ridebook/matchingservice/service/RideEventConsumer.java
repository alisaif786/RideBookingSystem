package com.ridebook.matchingservice.service;

import com.ridebook.matchingservice.event.RideRequestedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class RideEventConsumer {

    private final MatchingService matchingService;

    /**
     * listens to ride.requesteddd Kafka topiccc
     * Triggered every time ride service publishes a new ride request
     *
     * Flow:
     * Ride Service >> Kafkaaa (ride.requested) >> This Consumer >> MatchingService
     */


    @KafkaListener(topics = "ride.requested")
    public void consumeRideRequestedEvent(RideRequestedEvent event) {

        log.info("Received ride request event: {}", event.getRideId());

        try {

            matchingService.matchedDriverForRide(event);

        } catch (Exception e) {

            log.error(
                    "Failed to process ride request: {}",
                    event.getRideId(),
                    e
            );

            throw e;
        }
    }

}