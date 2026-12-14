
package com.ridebook.rideservice.exception;

public class RideAccessDeniedException extends RuntimeException {

    public RideAccessDeniedException(String message) {
        super(message);
    }
}
