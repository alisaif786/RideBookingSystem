
package com.ridebook.matchingservice.service;

import com.ridebook.matchingservice.client.LocationServiceClient;
import com.ridebook.matchingservice.dto.NearByDriverResponse;
import com.ridebook.matchingservice.event.RideMatchedEvent;
import com.ridebook.matchingservice.event.RideRequestedEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock
    private LocationServiceClient locationServiceClient;

    @Mock
    private KafkaTemplate<String, RideMatchedEvent> kafkaTemplate;

    @Mock
    private DriverReservationService driverReservationService;

    @InjectMocks
    private MatchingService matchingService;

    private RideRequestedEvent rideEvent;

    @BeforeEach
    void setUp() {

        rideEvent = new RideRequestedEvent(
                "rider-101",
                "ride-101",
                17.385,
                78.4867,
                "Pickup",
                17.40,
                78.49,
                "Drop"
        );
    }

    @Test
    void shouldReleaseDriverWhenKafkaPublishingFails() {

        NearByDriverResponse driver = new NearByDriverResponse(
                "driver-101",
                17.385,
                78.4867,
                1.2
        );

        when(locationServiceClient.getNearByDrivers(
                anyDouble(),
                anyDouble(),
                anyDouble()
        )).thenReturn(List.of(driver));

        when(driverReservationService.reserveDriver(
                "driver-101",
                "ride-101"
        )).thenReturn(true);

        CompletableFuture<SendResult<String, RideMatchedEvent>> failedFuture =
                new CompletableFuture<>();

        failedFuture.completeExceptionally(
                new RuntimeException("Kafka unavailable")
        );

        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                any(RideMatchedEvent.class)
        )).thenReturn(failedFuture);

        matchingService.matchedDriverForRide(rideEvent);

        verify(driverReservationService).releaseDriver(
                "driver-101",
                "ride-101"
        );
    }

    @Test
    void shouldNotReleaseDriverWhenKafkaPublishingSucceeds() {

        NearByDriverResponse driver = new NearByDriverResponse(
                "driver-101",
                17.385,
                78.4867,
                1.2
        );

        when(locationServiceClient.getNearByDrivers(
                anyDouble(),
                anyDouble(),
                anyDouble()
        )).thenReturn(List.of(driver));

        when(driverReservationService.reserveDriver(
                "driver-101",
                "ride-101"
        )).thenReturn(true);

        CompletableFuture<SendResult<String, RideMatchedEvent>> successFuture =
                new CompletableFuture<>();

        successFuture.complete(mock(SendResult.class));

        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                any(RideMatchedEvent.class)
        )).thenReturn(successFuture);

        matchingService.matchedDriverForRide(rideEvent);

        verify(driverReservationService, never())
                .releaseDriver(anyString(), anyString());
    }
}
