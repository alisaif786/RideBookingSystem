
package com.ridebook.matchingservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DriverReservationService {

    private final StringRedisTemplate redisTemplate;

    private static final String DRIVER_BUSY_KEY = "driver:busy:";
    private static final Duration RESERVATION_TTL =
            Duration.ofSeconds(30);

    private static final DefaultRedisScript<Long> RELEASE_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    if redis.call('GET', KEYS[1]) == ARGV[1] then
                        return redis.call('DEL', KEYS[1])
                    else
                        return 0
                    end
                    """,
                    Long.class
            );

    public boolean reserveDriver(String driverId, String rideId) {

        if (driverId == null || driverId.isBlank()
                || rideId == null || rideId.isBlank()) {
            throw new IllegalArgumentException(
                    "Driver ID and Ride ID are required"
            );
        }

        String key = DRIVER_BUSY_KEY + driverId;

        Boolean reserved = redisTemplate.opsForValue()
                .setIfAbsent(key, rideId, RESERVATION_TTL);

        return Boolean.TRUE.equals(reserved);
    }

    public boolean releaseDriver(String driverId, String rideId) {

        if (driverId == null || driverId.isBlank()
                || rideId == null || rideId.isBlank()) {
            return false;
        }

        String key = DRIVER_BUSY_KEY + driverId;

        Long deleted = redisTemplate.execute(
                RELEASE_SCRIPT,
                List.of(key),
                rideId
        );

        return Long.valueOf(1L).equals(deleted);
    }
}
