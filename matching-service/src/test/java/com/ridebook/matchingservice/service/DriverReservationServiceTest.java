package com.ridebook.matchingservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DriverReservationServiceTest {

    @Autowired
    private DriverReservationService reservationService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @BeforeEach
    void cleanRedis() {
        redisTemplate.delete("driver:busy:driver-101");
        redisTemplate.delete("driver:busy:driver-102");
    }

    @Test
    void firstRideShouldReserveDriver() {

        boolean result = reservationService.reserveDriver(
                "driver-101", "ride-A"
        );

        assertTrue(result);
    }

    @Test
    void secondRideShouldNotReserveAlreadyReservedDriver() {

        reservationService.reserveDriver("driver-101", "ride-A");

        boolean result = reservationService.reserveDriver(
                "driver-101", "ride-B"
        );

        assertFalse(result);
    }

    @Test
    void anotherDriverShouldBeReservable() {

        reservationService.reserveDriver("driver-101", "ride-A");

        boolean result = reservationService.reserveDriver(
                "driver-102", "ride-B"
        );

        assertTrue(result);
    }

    @Test
    void rideCannotReleaseAnotherRidesReservation() {

        reservationService.reserveDriver("driver-101", "ride-A");

        boolean released = reservationService.releaseDriver(
                "driver-101", "ride-B"
        );

        assertFalse(released);

        assertEquals(
                "ride-A",
                redisTemplate.opsForValue().get("driver:busy:driver-101")
        );
    }

    @Test
    void concurrentRidesShouldNotReserveSameDriver() throws Exception {

        int numberOfRequests = 10;

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfRequests);

        CountDownLatch ready = new CountDownLatch(numberOfRequests);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Boolean>[] results = new Future[numberOfRequests];

            for (int i = 0; i < numberOfRequests; i++) {

                final int rideNumber = i;

                results[i] = executor.submit(() -> {

                    ready.countDown();
                    start.await();

                    return reservationService.reserveDriver(
                            "driver-101",
                            "ride-" + rideNumber
                    );
                });
            }

            ready.await();
            start.countDown();

            int successfulReservations = 0;

            for (Future<Boolean> result : results) {
                if (result.get()) {
                    successfulReservations++;
                }
            }

            assertEquals(1, successfulReservations);

        } finally {
            executor.shutdownNow();
        }
    }
}
