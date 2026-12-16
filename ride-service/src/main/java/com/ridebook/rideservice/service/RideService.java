package com.ridebook.rideservice.service;

import com.ridebook.rideservice.dto.RideRequest;
import com.ridebook.rideservice.dto.RideResponse;
import com.ridebook.rideservice.event.RideRequestedEvent;
import com.ridebook.rideservice.exception.RideAccessDeniedException;
import com.ridebook.rideservice.model.Ride;
import com.ridebook.rideservice.model.RideStatus;
import com.ridebook.rideservice.repository.RideRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import com.ridebook.rideservice.exception.RideNotFoundException;
import com.ridebook.rideservice.exception.InvalidRideStateException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor

public class RideService {

    private final RideRepository rideRepository;
    private final KafkaTemplate<String, RideRequestedEvent> kafkaTemplate;

    private static final String RIDE_REQUESTED_TOPIC = "ride.requested";


    /**In this Method Dual Write Problem can occurs, lyk if request saved in db
    bt kafka failded to publish the event thn RideStatus vll always be Matching...
     to solve it we can use TRANSACTIONAL OUTBOX DP*/
    //Create ride in DB with Ride_requested....
    public RideResponse requestRide(RideRequest request){
        log.info("New Ride Request from Rider: {}", request.getRiderId());

        //save ride to the DB....
        Ride ride = new Ride();
        ride.setRiderId(request.getRiderId());
        ride.setPickupLatitude(request.getPickupLatitude());
        ride.setPickupLongitude(request.getPickupLongitude());
        ride.setPickupAddress(request.getPickupAddress());
        ride.setDropLatitude(request.getDropLatitude());
        ride.setDropLongitude(request.getDropLongitude());
        ride.setDropAddress(request.getDropAddress());
        ride.setStatus(RideStatus.MATCHING);

        ride.setEstimatedFare(calculateEstimateFare(request));

        Ride savedRide = rideRepository.save(ride);

        //publish event to Kafka
        //Matching service will consume this and find nearest driver
        RideRequestedEvent event = new RideRequestedEvent(
                savedRide.getId(),
                savedRide.getRiderId(),
                savedRide.getPickupLatitude(),
                savedRide.getPickupLongitude(),
                savedRide.getPickupAddress(),
                savedRide.getDropLatitude(),
                savedRide.getDropLongitude(),
                savedRide.getDropAddress()
        );
        kafkaTemplate.send(RIDE_REQUESTED_TOPIC, savedRide.getId(), event);
        log.info("RideRequestedEvent published to Kafka for ride: {}", savedRide.getId());

        return mapToResponse(savedRide);
    }

    @Transactional
    public void updateRideWithDriver(String rideId, String driverId) {

        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("Driver ID is required");
        }

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() ->
                        new RideNotFoundException("Ride not found: " + rideId));

        if (ride.getStatus() != RideStatus.MATCHING) {
            throw new InvalidRideStateException(
                    "Driver cannot be assigned. Current ride status: "
                            + ride.getStatus()
            );
        }

        ride.setDriverId(driverId);
        ride.setStatus(RideStatus.DRIVER_ASSIGNED);

        rideRepository.save(ride);
    }

    @Transactional
    public RideResponse startRide(String rideId, String driverId) {

        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("Driver ID is required");
        }

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() ->
                        new RideNotFoundException("Ride not found: " + rideId));

        if (ride.getStatus() != RideStatus.DRIVER_ARRIVING) {
            throw new InvalidRideStateException(
                    "Ride cannot be started. Current status: " + ride.getStatus()
            );
        }

        if (!driverId.equals(ride.getDriverId())) {
            throw new RideAccessDeniedException(
                    "Only the assigned driver can start this ride"
            );
        }

        ride.setStatus(RideStatus.RIDE_STARTED);
        ride.setStartedAt(LocalDateTime.now());

        Ride savedRide = rideRepository.save(ride);

        return mapToResponse(savedRide);
    }

    @Transactional
    public RideResponse acceptRide(String rideId, String driverId) {

        // 1. Validate input
        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("Driver ID is required");
        }

        // 2. Find ride
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() ->
                        new RideNotFoundException("Ride not found: " + rideId));

        // 3. Check ride state
        if (ride.getStatus() != RideStatus.DRIVER_ASSIGNED) {
            throw new InvalidRideStateException(
                    "Ride cannot be accepted. Current status: " + ride.getStatus()
            );
        }

        // 4. Verify assigned driver
        if (!driverId.equals(ride.getDriverId())) {
            throw new RideAccessDeniedException(
                    "Only the assigned driver can accept this ride"
            );
        }

        // 5. Update state
        ride.setStatus(RideStatus.ACCEPTED);

        Ride savedRide = rideRepository.save(ride);

        return mapToResponse(savedRide);
    }

    @Transactional
    public RideResponse driverArriving(String rideId, String driverId) {

        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("Driver ID is required");
        }

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() ->
                        new RideNotFoundException("Ride not found: " + rideId));

        if (ride.getStatus() != RideStatus.ACCEPTED) {
            throw new InvalidRideStateException(
                    "Driver cannot mark arrival. Current status: " + ride.getStatus()
            );
        }

        if (!driverId.equals(ride.getDriverId())) {
            throw new RideAccessDeniedException(
                    "Only the assigned driver can mark arrival"
            );
        }

        ride.setStatus(RideStatus.DRIVER_ARRIVING);

        Ride savedRide = rideRepository.save(ride);

        return mapToResponse(savedRide);
    }
    @Transactional
    public RideResponse completeRide(String rideId) {

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() ->
                        new RideNotFoundException("Ride not found: " + rideId));

        if (ride.getStatus() != RideStatus.RIDE_STARTED) {
            throw new InvalidRideStateException(
                    "Ride cannot be completed. Current status: "
                            + ride.getStatus()
            );
        }

        ride.setStatus(RideStatus.COMPLETED);
        ride.setCompletedAt(LocalDateTime.now());
        ride.setActualFare(ride.getEstimatedFare());

        Ride savedRide = rideRepository.save(ride);

        return mapToResponse(savedRide);
    }

    @Transactional
    public RideResponse cancelRide(String rideId) {

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RideNotFoundException("Ride not found: " + rideId));

        RideStatus currentStatus = ride.getStatus();

        if (currentStatus != RideStatus.REQUESTED
                && currentStatus != RideStatus.MATCHING
                && currentStatus != RideStatus.ACCEPTED && currentStatus != RideStatus.DRIVER_ASSIGNED) {

            throw new InvalidRideStateException(
                    "Ride cannot be cancelled from status: " + currentStatus
            );
        }

        ride.setStatus(RideStatus.CANCELLED);

        return mapToResponse(ride);
    }

    public RideResponse getRideById(String rideId){
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RideNotFoundException("Ride not found: " + rideId));

        return mapToResponse(ride);
    }

    public List<RideResponse> getRidesByRider(String riderId){
        return rideRepository.findByRiderIdOrderByCreatedAtDesc(riderId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private double calculateEstimateFare(RideRequest request) {

        double lat1 = Math.toRadians(request.getPickupLatitude());
        double lon1 = Math.toRadians(request.getPickupLongitude());

        double lat2 = Math.toRadians(request.getDropLatitude());
        double lon2 = Math.toRadians(request.getDropLongitude());

        double dLat = lat2 - lat1;
        double dLon = lon2 - lon1;

        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(lat1)
                * Math.cos(lat2)
                * Math.pow(Math.sin(dLon / 2), 2);

        double c = 2 * Math.asin(Math.sqrt(a));

        double distanceKm = 6371 * c;

        double baseFare = 50;
        double perKmRate = 12;

        double fare = baseFare + (distanceKm * perKmRate);

        return Math.round(fare * 100.0) / 100.0;
    }


    private RideResponse mapToResponse(Ride ride){
        RideResponse response = new RideResponse();
        response.setId(ride.getId());
        response.setRiderId(ride.getRiderId());
        response.setDriverId(ride.getDriverId());
        response.setPickupLatitude(ride.getPickupLatitude());
        response.setPickupLongitude(ride.getPickupLongitude());
        response.setPickupAddress(ride.getPickupAddress());
        response.setDropLatitude(ride.getDropLatitude());
        response.setDropLongitude(ride.getDropLongitude());
        response.setDropAddress(ride.getDropAddress());
        response.setStatus(ride.getStatus());
        response.setEstimatedFare(ride.getEstimatedFare());
        response.setActualFare(ride.getActualFare());
        response.setCreatedAt(ride.getCreatedAt());
        response.setStartedAt(ride.getStartedAt());
        response.setCompletedAt(ride.getCompletedAt());
        return response;
    }

}