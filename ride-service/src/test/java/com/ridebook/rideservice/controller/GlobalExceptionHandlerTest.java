package com.ridebook.rideservice.controller;

import com.ridebook.rideservice.Controller.GlobalExceptionHandler;
import com.ridebook.rideservice.model.Ride;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    @Test
    void shouldReturn409ForOptimisticLockingConflict() {

        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ObjectOptimisticLockingFailureException exception =
                new ObjectOptimisticLockingFailureException(
                        Ride.class, "ride-123"
                );

        var response = handler.handleOptimisticLockingFailure(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "Ride was modified by another request. Please retry.",
                response.getBody().get("error")
        );
    }
}