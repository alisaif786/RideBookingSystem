# 🚕 RideFlow — Distributed Ride Matching Platform

RideFlow is a backend-focused **ride booking and driver matching platform** built with **Java, Spring Boot, Microservices, Apache Kafka, Redis GEO, MySQL, OpenFeign, and Docker**.

The system demonstrates an event-driven architecture where ride requests are processed asynchronously, nearby drivers are discovered using Redis Geospatial capabilities, and suitable drivers are matched through a dedicated matching service.

---

## 🏗️ Architecture

```text
                         Client
                           |
                           v
                  +------------------+
                  |   Ride Service   |
                  |   Spring Boot    |
                  +--------+---------+
                           |
                           v
                         MySQL
                           |
                    ride.requested
                           |
                           v
                       +-------+
                       | Kafka |
                       +---+---+
                           |
                           v
                +----------------------+
                |   Matching Service   |
                |     Spring Boot      |
                +----------+-----------+
                           |
                        OpenFeign
                           |
                           v
                +----------------------+
                |   Location Service   |
                |     Spring Boot      |
                +----------+-----------+
                           |
                           v
                       Redis GEO
```

---

## ⚙️ Tech Stack

* **Java 17**
* **Spring Boot**
* **Spring Data JPA / Hibernate**
* **MySQL**
* **Apache Kafka**
* **Redis GEO**
* **OpenFeign**
* **Maven**
* **Docker & Docker Compose**
* **JUnit / Mockito**

---

## 🧩 Microservices

### Ride Service

Handles the ride lifecycle and persistence.

**Responsibilities:**

* Ride request creation
* Fare calculation
* Ride persistence
* Ride status management
* Ride start/completion
* Ride cancellation
* Ride history
* Driver assignment

---

### Location Service

Manages real-time driver locations using Redis Geospatial capabilities.

**Responsibilities:**

* Driver location updates
* Nearby-driver discovery
* Radius-based location search
* Distance calculation
* Driver location management

---

### Matching Service

Responsible for finding and selecting suitable drivers for incoming ride requests.

**Responsibilities:**

* Consume ride requests from Kafka
* Retrieve nearby drivers
* Evaluate available drivers
* Rank matching candidates
* Select a suitable driver
* Publish ride-matching events

---

## 🔄 Ride Flow

```text
Rider
  |
  | Request Ride
  v
Ride Service
  |
  | Save Ride
  v
MySQL
  |
  | ride.requested
  v
Kafka
  |
  v
Matching Service
  |
  | Find Nearby Drivers
  v
Location Service
  |
  v
Redis GEO
  |
  | Nearby Drivers
  v
Matching Service
  |
  | Select Driver
  |
  | ride.matched
  v
Kafka
  |
  v
Ride Service
  |
  v
Driver Assigned
```

---

## 🚦 Ride Lifecycle

```text
REQUESTED
    ↓
MATCHING
    ↓
ACCEPTED
    ↓
RIDE_STARTED
    ↓
COMPLETED
```

Rides can also be cancelled according to the applicable ride state.

---

## 📨 Event-Driven Communication

RideFlow uses Apache Kafka for asynchronous communication between services.

### `ride.requested`

Published by **Ride Service** and consumed by **Matching Service**.

Used to initiate the driver-matching process without tightly coupling ride creation with driver matching.

### `ride.matched`

Published by **Matching Service** after a suitable driver is selected and consumed by **Ride Service** to update the ride with the assigned driver.

---

## 📍 Redis GEO Driver Matching

Driver coordinates are stored using Redis Geospatial functionality.

When a ride is requested:

```text
Pickup Location
      ↓
Redis GEO Search
      ↓
Nearby Drivers
      ↓
Distance / Availability
      ↓
Driver Selection
```

This allows the system to perform efficient proximity-based driver discovery without querying the relational database for every location search.

---

## 🗄️ Data Persistence

MySQL is used for persistent ride data including:

* Ride ID
* Rider ID
* Driver ID
* Pickup / drop coordinates
* Pickup / drop locations
* Ride status
* Estimated fare
* Actual fare
* Ride timestamps

Redis is used for location-oriented, geospatial driver data.

---

## 🐳 Infrastructure

The development environment is containerized using Docker Compose.

```text
Docker Compose
├── MySQL
├── Redis
├── Kafka
└── ZooKeeper
```

The Spring Boot services communicate with these infrastructure components through their respective configurations.

---

## 🔌 Core APIs

### Ride Service

```http
POST /api/v1/rides/request
GET  /api/v1/rides/{rideId}
POST /api/v1/rides/{rideId}/start
POST /api/v1/rides/{rideId}/complete
POST /api/v1/rides/{rideId}/cancel
GET  /api/v1/rides/rider/{riderId}
```

### Location Service

```http
POST /api/v1/location/drivers/update
GET  /api/v1/location/drivers/nearby
```

---

## 🎯 Key Backend Concepts Demonstrated

* Microservices architecture
* REST API development
* Event-driven architecture
* Asynchronous Kafka communication
* Redis Geospatial indexing
* Database persistence with JPA
* Service-to-service communication using OpenFeign
* Ride state management
* Driver proximity matching
* Dockerized infrastructure
* Unit testing

---

## 📌 Project Highlights

* Designed a **3-service Spring Boot microservices architecture** for ride booking and driver matching.
* Implemented **Kafka-based asynchronous communication** between ride and matching services.
* Implemented **Redis GEO-based nearby-driver discovery**.
* Used **OpenFeign** for synchronous communication between Matching and Location services.
* Implemented persistent ride management using **Spring Data JPA and MySQL**.
* Containerized supporting infrastructure using **Docker Compose**.

---

## 👨‍💻 Author

**Saif Ali**

Java Backend Developer | Spring Boot | Microservices | Kafka | Redis

[GitHub](https://github.com/alisaif786)
