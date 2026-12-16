package com.ridebook.rideservice.repository;

import com.ridebook.rideservice.model.Ride;
import com.ridebook.rideservice.model.RideStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import jakarta.persistence.EntityManager;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@org.springframework.test.context.TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:ride_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class RideOptimisticLockingTest {

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private EntityManager entityManager;


    @Test
    void shouldPreventUpdatingRideWithStaleVersion() {

        // 1. Create and save a ride for testng
        Ride ride = new Ride();
        ride.setRiderId("rider-101");
        ride.setPickupLatitude(17.385);
        ride.setPickupLongitude(78.4867);
        ride.setPickupAddress("Ameerpet");
        ride.setDropLatitude(17.44);
        ride.setDropLongitude(78.39);
        ride.setDropAddress("Gachibowli");
        ride.setStatus(RideStatus.DRIVER_ASSIGNED);

        Ride savedRide = rideRepository.saveAndFlush(ride);

        // 2. Read the ride and keep an old copy
        entityManager.clear();

        Ride staleRide = rideRepository.findById(savedRide.getId())
                .orElseThrow();

        // 3. Another update changes the database version
        entityManager.clear();

        Ride currentRide = rideRepository.findById(savedRide.getId())
                .orElseThrow();

        currentRide.setStatus(RideStatus.ACCEPTED);
        rideRepository.saveAndFlush(currentRide);

        // 4. Try updating with the old version
        staleRide.setStatus(RideStatus.CANCELLED);

        assertThrows(
                jakarta.persistence.OptimisticLockException.class,
                () -> {
                    entityManager.merge(staleRide);
                    entityManager.flush();
                }
        );
    }
}