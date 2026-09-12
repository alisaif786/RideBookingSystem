# 🚕 RideFlow — Distributed Ride Matching Platform

RideFlow is a backend-heavy **distributed ride booking and driver matching platform** built with **Java, Spring Boot, Microservices, Apache Kafka, Redis GEO, MySQL, OpenFeign, and Docker**.

The system is designed around an event-driven architecture where ride requests are persisted, published through Kafka, matched with nearby drivers using Redis geospatial capabilities, and asynchronously updated once a driver is selected.

The project focuses on practical backend engineering concepts including **microservices, asynchronous communication, service-to-service communication, geospatial search, database persistence, business-state validation, fault handling, and containerized infrastructure**.

---

## 🏗️ Architecture

```text
                         Client
                           |
                           | REST API
                           v
                  +--------------------+
                  |    Ride Service    |
                  |       :8083        |
                  +---------+----------+
                            |
                     ride.requested
                            |
                            v
                         Kafka
                            |
                            v
                  +--------------------+
                  |  Matching Service  |
                  |       :8084        |
                  +---------+----------+
                            |
                         OpenFeign
                            |
                            v
                  +--------------------+
                  |  Location Service  |
                  |       :8082        |
                  +---------+----------+
                            |
                            v
                       Redis GEO


                  Matching Service
                         |
                    ride.matched
                         |
                         v
                       Kafka
                         |
                         v
                   Ride Service
                         |
                         v
                  Driver Assigned
🔄 Core Ride Flow
Ride Request
     ↓
Ride Service
     ↓
Persist Ride in MySQL
     ↓
Publish ride.requested
     ↓
Kafka
     ↓
Matching Service
     ↓
Find Nearby Drivers
     ↓
Redis GEO
     ↓
Filter Available Drivers
     ↓
Select Driver
     ↓
Publish ride.matched
     ↓
Kafka
     ↓
Ride Service
     ↓
Assign Driver

The use of Kafka decouples ride creation from driver matching, allowing the matching workflow to operate asynchronously.

🧩 Microservices
Ride Service — 8083

Responsible for ride management and the ride lifecycle.

Ride creation
Request validation
Fare calculation
MySQL persistence
Driver assignment
Ride retrieval
Rider ride history
Ride state management
Ride start, completion, and cancellation
Location Service — 8082

Responsible for driver location management.

Driver location updates
Redis GEO storage
Nearby-driver discovery
Radius-based searches
Driver location removal
Matching Service — 8084

Responsible for driver matching.

Consumes ride.requested
Retrieves nearby drivers
Filters unavailable drivers
Selects a suitable driver
Tracks busy drivers during runtime
Publishes ride.matched
📨 Event-Driven Communication

RideFlow uses Apache Kafka for asynchronous communication between services.

ride.requested

Published by Ride Service after a ride is created.

Ride Service
     |
     v
ride.requested
     |
     v
Kafka
     |
     v
Matching Service
ride.matched

Published by Matching Service after a suitable driver is selected.

Matching Service
       |
       v
ride.matched
       |
       v
Kafka
       |
       v
Ride Service

This event-driven approach keeps the core ride and matching responsibilities independently handled by their respective services.

📍 Redis GEO Driver Matching

Driver locations are stored using Redis GEO to support efficient proximity-based searches.

Example:

{
  "driverId": "driver-101",
  "latitude": 17.4474,
  "longitude": 78.3762
}

The matching process uses:

Pickup Location
      ↓
Redis GEO Radius Search
      ↓
Nearby Drivers
      ↓
Availability Filter
      ↓
Driver Selection

The default driver search radius is 5 KM.

🚦 Ride Lifecycle

Ride state transitions are controlled by the backend:

MATCHING
    ↓
ACCEPTED
    ↓
RIDE_STARTED
    ↓
COMPLETED

Cancellation is also supported according to the implemented business rules.

Invalid state transitions are rejected through centralized exception handling.

🚗 Driver Availability

The Matching Service maintains a runtime set of assigned drivers to prevent the same driver from being assigned to multiple active rides simultaneously.

Ride A → driver-101 → BUSY

Ride B → driver-101 → Not eligible

This availability mechanism is currently maintained in application memory and can be evolved into persistent driver-state management as the system grows.

🔌 REST APIs
Ride Service
POST /api/v1/rides/request
GET  /api/v1/rides/{rideId}
GET  /api/v1/rides/rider/{riderId}
PUT  /api/v1/rides/{rideId}/start
PUT  /api/v1/rides/{rideId}/complete
PUT  /api/v1/rides/{rideId}/cancel
Location Service
POST   /api/v1/locations/drivers/update
GET    /api/v1/locations/drivers/nearby
DELETE /api/v1/locations/drivers/{driverID}
🗄️ Data Layer
MySQL

Used for persistent transactional ride data:

Ride information
Rider information
Driver assignment
Pickup and drop details
Ride status
Fare information
Ride timestamps
Redis

Used for high-speed geospatial driver data:

Driver coordinates
Nearby-driver lookup
Radius-based searches

This separates transactional business data from location-oriented data.

🛠️ Technology Stack
Technology	Purpose
Java 17	Backend development
Spring Boot	Microservices and REST APIs
Spring Data JPA	Data persistence
Hibernate	ORM
MySQL	Transactional data
Apache Kafka	Event-driven communication
Redis GEO	Geospatial driver search
OpenFeign	Service-to-service communication
Maven	Build and dependency management
Docker	Containerization
Docker Compose	Infrastructure orchestration
Postman	API testing
🧪 Testing & Validation

The core system has been validated through end-to-end API testing.

Tested scenarios include:

Ride creation and persistence
Driver location updates
Nearby-driver discovery
Kafka event publishing and consumption
Driver matching
Driver assignment
Complete ride lifecycle
Ride cancellation
Invalid ride-state operations
Ride-not-found handling
No-driver scenarios
Driver availability
Duplicate active-driver assignment prevention
Request validation and error handling
🐳 Running the Project
Start Infrastructure
docker compose up -d

Infrastructure includes:

MySQL
Redis
Kafka
ZooKeeper
Start Services

Run the Spring Boot services:

Location Service  → 8082
Ride Service      → 8083
Matching Service  → 8084
Example Ride Request
POST http://localhost:8083/api/v1/rides/request
{
  "riderId": "rider-101",
  "pickupLatitude": 17.4474,
  "pickupLongitude": 78.3762,
  "pickupAddress": "SR Nagar, Hyderabad",
  "dropLatitude": 17.435,
  "dropLongitude": 78.407,
  "dropAddress": "Ameerpet, Hyderabad"
}
📂 Project Structure
RideBookingSystem/
│
├── ride-service/
│   ├── src/
│   └── pom.xml
│
├── location-service/
│   ├── src/
│   └── pom.xml
│
├── matching-service/
│   ├── src/
│   └── pom.xml
│
├── docker-compose.yml
├── pom.xml
└── README.md
🔐 Planned Enhancements

The core ride-booking and matching workflow is implemented. The next layer of development focuses on production-oriented capabilities:

JWT-based authentication and authorization
Spring Security
Swagger / OpenAPI documentation
Automated unit and integration testing
Persistent driver availability
Improved driver matching strategy
Driver release after ride completion/cancellation
Application monitoring and health checks
CI/CD pipeline
Cloud deployment
💡 Key Engineering Highlights
Designed a 3-service Spring Boot microservices architecture
Implemented Kafka-based asynchronous communication
Implemented Redis GEO-based nearby-driver discovery
Used OpenFeign for synchronous inter-service communication
Implemented MySQL-backed transactional ride management
Implemented ride lifecycle and state validation
Added runtime driver availability handling
Implemented centralized exception handling
Containerized infrastructure using Docker Compose
Validated the distributed ride flow through end-to-end API testing
👨‍💻 Author

Saif Ali

Java Backend Developer

Java | Spring Boot | Microservices | Kafka | Redis | MySQL | Docker

GitHub:
https://github.com/alisaif786
