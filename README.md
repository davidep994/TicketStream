# TicketStream — Real-Time Seat Reservation

TicketStream prevents double booking when many people try to reserve the same seat at the same time.

**One seat. One winner. Visible to everyone in real time.**

## Current core

- Redis `SET NX` seat locks with a five-minute TTL
- WebSocket/STOMP seat-status broadcasts
- PostgreSQL persistence for events, seats and reservations
- Generated seat maps with prices and availability
- Synthetic Zurich Film Night demo event
- Organizer/customer registration, BCrypt login and JWT roles
- Redis seat holds with owner token, TTL, safe release and WebSocket updates
- Simulated payment with transactional, idempotent seat confirmation
- Angular seat-map dashboard with countdown and WebSocket updates
- Spring Boot 4.2 and Java 21

## Target architecture

```text
Angular seat map
      |
      v
Spring Boot API ---- Redis seat locks (owner + expiry)
      |                         |
      v                         v
PostgreSQL reservations    WebSocket seat updates
      |
      v
Simulated payment -> transactional confirmation
```

## Local development

Prerequisites: Java 21, Docker Desktop.

Copy `.env.example` to `.env`, set local values, start infrastructure with Docker Compose, then run:

```powershell
.\mvnw.cmd spring-boot:run
```

## Frontend

```powershell
cd frontend
npm install
npm start
```

Open `http://localhost:4200`. The dashboard talks to the backend on `http://localhost:8083` during local development.

## Screenshots

### Login

![TicketStream login](docs/screenshots/login.png)

### Real-time seat map

![TicketStream seat map](docs/screenshots/seat-map.png)

## Live demo

**https://tickets.davidepinna.dev**

Demo login is pre-filled. Data and payments are synthetic.

## Roadmap

- [x] Phase 1: professional foundations, README and CI
- [x] Phase 2: persistent events, seats and reservations
- [x] Phase 3: users, JWT and ownership
- [x] Phase 4: Redis lock owner, expiry, release and WebSocket updates
- [x] Phase 5: simulated payment and idempotent confirmation
- [x] Phase 6: Angular seat-map dashboard
- [x] Phase 7: deployment and portfolio release

## Author

Davide Pinna — Java and Spring Boot developer in Zürich.
