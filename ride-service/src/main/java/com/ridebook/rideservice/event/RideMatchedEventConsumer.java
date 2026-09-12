package com.ridebook.rideservice.event;

import com.ridebook.rideservice.service.RideService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class RideMatchedEventConsumer {

    private final RideService rideService;

    @KafkaListener(
            topics = "ride.matched",
            groupId = "ride-service-group"
    )
    public void consumeRideMatchedEvent(RideMatchedEvent event) {
        log.info(
                "Received ride.matched event: rideId={}, driverId={}",
                event.getRideId(),
                event.getDriverId()
        );
        rideService.updateRideWithDriver(event.getRideId(),
                event.getDriverId()
        );
    }
}