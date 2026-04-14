# 🍿 TicketStream - Real-Time Seat Reservation Engine

A high-performance, event-driven microservice demonstrating concurrency management and real-time bidirectional communication for ticket booking systems (cinemas, flights, concerts).

---

## 🏗️ Architecture & Tech Stack

This project solves the classic "Double-Booking Problem" using distributed locks and broadcasts state changes to all connected clients in milliseconds.

* **Backend:** Java 17 & Spring Boot 3.x
* **Real-Time Communication:** Spring WebSockets (STOMP protocol)
* **In-Memory Data Grid / Distributed Lock:** Redis
* **Persistent Storage:** PostgreSQL 15
* **Frontend Visualization:** Vanilla HTML/JS with SockJS & Stomp.js
* **Infrastructure:** Docker & Docker Compose

---

## ✨ Key Features

1. **Concurrency Control (Distributed Locking):** Utilizes Redis `setIfAbsent` (SETNX) to ensure atomic operations. If 1,000 users click the same seat at the exact same millisecond, only one request will successfully acquire the lock.
2. **Real-Time Broadcasting:** Once a seat is locked, the server pushes a JSON payload via WebSockets to all active clients, instantly updating their UI without polling.
3. **TTL (Time-To-Live) Expiration:** Locks in Redis are configured with a 5-minute expiration timer. If the user doesn't complete the purchase, the lock automatically dissolves, freeing the seat.

---

## 🚀 Getting Started

### Prerequisites
* [Docker Desktop](https://www.docker.com/products/docker-desktop/) installed and running.
* Java 17+ and Maven (if compiling locally).

### 1. Boot up the Infrastructure (Database & Cache)
Spin up the Redis and PostgreSQL containers:

```bash
docker-compose up -d
```

### 2. Start the Application
Run the Spring Boot application from your IDE or via Maven:

```bash
mvn spring-boot:run
```

### 3. Experience the Real-Time Magic 🪄
1. Open your browser and navigate to http://localhost:8081.

2. Open a second tab (or an Incognito window) and navigate to the same URL to simulate a second concurrent user.

3. Place the windows side-by-side.

4. Click any available seat in Window A. Watch as the seat instantly turns orange (Locked) in both windows simultaneously.

5. Attempt to click the locked seat in Window B to see the conflict rejection in action.


### 🧠 System Flow Diagram
1. Client A clicks a seat -> POST /api/seats/{id}/lock

2. Spring Boot attempts to write to Redis (setIfAbsent).

3. If successful -> Redis stores the lock with a 5-min TTL.

4. Spring Boot sends a STOMP message to /topic/seats.

5. Client A & Client B receive the message and update their UI instantly.

### 👤 Autor
Davide - Desarrollo y Arquitectura