package com.ridebook.rideservice.Controller;


import com.ridebook.rideservice.dto.RideRequest;
import com.ridebook.rideservice.dto.RideResponse;
import com.ridebook.rideservice.service.RideService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rides")
@Slf4j
@RequiredArgsConstructor
public class RideController {

    private final RideService rideService;

    @PostMapping("/request")
    public ResponseEntity<RideResponse> requestRide(@Valid @RequestBody RideRequest rideRequest){
        log.info("Ride request received from Rider: {}", rideRequest.getRiderId());
        RideResponse rideResponse= rideService.requestRide(rideRequest);
        return new ResponseEntity<>(rideResponse, HttpStatus.CREATED);
    }

    @GetMapping("/{rideId}")
    public  ResponseEntity<RideResponse> getRideById(@PathVariable String rideId){
        return  ResponseEntity.ok(rideService.getRideById(rideId));

    }

    @GetMapping("/rider/{riderId}")
    public ResponseEntity<List<RideResponse>> getRidesByRider(@PathVariable String riderId){
        return ResponseEntity.ok(rideService.getRidesByRider(riderId));
    }


    @PutMapping("/{rideId}/accept")
    public ResponseEntity<RideResponse> acceptRide(
            @PathVariable String rideId,
            @RequestParam String driverId) {

        return ResponseEntity.ok(
                rideService.acceptRide(rideId, driverId)
        );
    }

    @PutMapping("/{rideId}/arriving")
    public ResponseEntity<RideResponse> driverArriving(
            @PathVariable String rideId,
            @RequestParam String driverId) {

        return ResponseEntity.ok(
                rideService.driverArriving(rideId, driverId)
        );
    }

    //Rider starts Ride
    @PutMapping("/{rideId}/start")
    public ResponseEntity<RideResponse> startRide(
            @PathVariable String rideId,
            @RequestParam String driverId) {

        return ResponseEntity.ok(
                rideService.startRide(rideId, driverId)
        );
    }

    @PutMapping("/{rideId}/complete")
    public ResponseEntity<RideResponse> completeRide(@PathVariable String rideId){
        return ResponseEntity.ok(rideService.completeRide(rideId));
    }

    @PutMapping("/{rideId}/cancel")
    public ResponseEntity<RideResponse> cancelRide(@PathVariable String rideId){
        return ResponseEntity.ok(rideService.cancelRide(rideId));
    }

}
