# FlashQueue

A ticket-booking backend built to answer one question: **what happens when thousands of users try to book the last few seats at the same instant?**

FlashQueue first reproduces the classic **overselling race condition** (many users booking the same seat), then fixes it three different ways, and measures how each fix behaves under concurrent load.

---

## Table of contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Getting started](#getting-started)
- [API reference](#api-reference)
- [The concurrency experiment](#the-concurrency-experiment)
- [Key learnings](#key-learnings)
- [Project structure](#project-structure)
- [Future improvements](#future-improvements)

---

## Features

- **JWT authentication** with BCrypt password hashing and role-based access (`USER`, `ADMIN`)
- **Event and seat management**: admins create events, and seats are generated automatically
- **Seat booking** with three interchangeable concurrency strategies:
    1. Database unique constraint
    2. Pessimistic locking (`SELECT ... FOR UPDATE`)
    3. Optimistic locking (`@Version`)
- **Atomic inventory counter** using a single SQL `UPDATE`, which avoids lost updates
- **Concurrency test suite** that fires 50 simultaneous threads at a single seat
- **Consistent error responses** through a global exception handler (400, 401, 403, 404, 409)
- **Input validation** with Bean Validation
- **One-command database setup** with Docker Compose

---
## Semantic event search

Search events in natural language. Events are embedded with Spring AI (all-MiniLM-L6-v2, runs locally, no API key) and stored in pgvector with an HNSW index and cosine distance.

**Setup:** run `docker compose up -d`, then start the app. The first start downloads the model, so it needs internet once.

```bash
curl "http://localhost:8080/api/events/search?q=live%20concert&maxPrice=2000"
```

- Returns up to 10 events, most similar first.
- Events have optional `category` and `city` fields.
- Admins can edit and re-index an event with `PUT /api/events/{id}`.
- Events created before this feature aren't searchable until updated.
- `./mvnw test` mocks the vector store but still needs PostgreSQL.

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot (Web, Data JPA, Security, Validation, Actuator) |
| Database | PostgreSQL 16 |
| Auth | Spring Security, JWT (jjwt), BCrypt |
| Build | Maven |
| Testing | JUnit 5, AssertJ, `@SpringBootTest` |
| Infrastructure | Docker, Docker Compose |

---

## Architecture

A standard layered design: controllers handle HTTP, services hold business logic, and repositories talk to the database.

```
Client
  |
  v
[ JwtAuthFilter ]  -> reads the Bearer token, authenticates the request
  |
  v
[ Controller ]     -> validates input, maps DTOs
  |
  v
[ Service ]        -> @Transactional business logic, locking strategy
  |
  v
[ Repository ]     -> Spring Data JPA
  |
  v
PostgreSQL
```

### Data model

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : makes
    EVENTS ||--o{ SEATS : has
    SEATS ||--o| BOOKINGS : "booked as"

    USERS {
        bigint id PK
        string email UK
        string password_hash
        string role
    }
    EVENTS {
        bigint id PK
        string name
        string venue
        timestamp event_time
        decimal price
        int total_seats
        int available_seats
    }
    SEATS {
        bigint id PK
        bigint event_id FK
        string seat_number
        string status
        bigint version
    }
    BOOKINGS {
        bigint id PK
        bigint user_id FK
        bigint seat_id FK "UNIQUE"
        timestamp created_at
    }
```

---

## Getting started

### Prerequisites

- JDK 21
- Docker Desktop (running)
- Maven (or use the included wrapper)

### 1. Start PostgreSQL

```bash
docker compose up -d
```

This starts PostgreSQL 16 on port `5432` with database `flashqueue`, user `flash`, password `flash123` (local demo credentials only).

### 2. Run the application

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows
.\mvnw.cmd spring-boot:run
```

The API is now available at `http://localhost:8080`.

### 3. (Optional) Set your own JWT secret

A throwaway development secret is used by default. For anything beyond local use, set your own Base64 key of at least 32 bytes:

```bash
# Linux / macOS
export JWT_SECRET=$(openssl rand -base64 32)

# Windows PowerShell
$env:JWT_SECRET = [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
```

### 4. Create an admin user

There is deliberately no "register as admin" endpoint, since that would be a security hole. Register normally, then promote the user in the database:

```bash
docker exec -it flashqueue-postgres psql -U flash -d flashqueue \
  -c "UPDATE users SET role='ADMIN' WHERE email='you@example.com';"
```

### 5. Run the tests

The concurrency tests need PostgreSQL running (step 1).

```bash
./mvnw test -Dtest=OversellTest
```

> The tests write to your local dev database. Each run creates a "Race Test Event".

---

## API reference

Authenticated endpoints need the header `Authorization: Bearer <token>`.

### Auth

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Create an account and receive a JWT |
| POST | `/api/auth/login` | Public | Log in and receive a JWT |
| GET | `/api/auth/me` | Authenticated | Current user info |

### Events

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/events` | ADMIN | Create an event (seats are generated automatically) |
| GET | `/api/events` | Public | List all events |
| GET | `/api/events/{id}` | Public | Get one event |
| GET | `/api/events/{id}/seats` | Public | List seats and their status |

### Bookings

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/bookings` | Authenticated | Book a seat |
| GET | `/api/bookings/mine` | Authenticated | List your bookings |

### Example

```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Jane Doe","email":"jane@example.com","password":"password123"}'

# Book seat 1 (use the token from the response above)
curl -X POST http://localhost:8080/api/bookings \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"seatId": 1}'
```

### Error format

```json
{
  "timestamp": "2026-12-01T10:15:30Z",
  "status": 409,
  "error": "Seat S1 is already taken"
}
```

| Status | Meaning |
|---|---|
| 400 | Validation failed (the response lists each field) |
| 401 | Missing, invalid, or expired token |
| 403 | Authenticated but not allowed (for example a USER creating an event) |
| 404 | Resource not found |
| 409 | Seat already taken, or duplicate email |

---

## The concurrency experiment

### The problem

The first booking implementation looked correct. It read the seat, checked `status == AVAILABLE`, set it to `BOOKED`, and saved a booking, all inside `@Transactional`. This is a **check-then-act** pattern. With PostgreSQL's default `READ COMMITTED` isolation, several transactions can read `AVAILABLE` before any of them commits, so they all succeed.

### The test

50 threads are released at the same instant, all booking **one** seat. Exactly one booking should exist afterwards.

### Results

| Strategy | Winners | Rejected (saw BOOKED) | Conflicts (DB-level) | Bookings in DB | Time |
|---|---|---|---|---|---|
| **Unprotected (the bug)** | **10** | 40 | n/a | **10 (expected 1)** | n/a |
| 1. Unique constraint | 1 | _fill in_ | _fill in_ | 1 | _fill in_ ms |
| 2. Pessimistic lock | 1 | _fill in_ | _fill in_ | 1 | _fill in_ ms |
| 3. Optimistic lock | 1 | _fill in_ | _fill in_ | 1 | _fill in_ ms |

> The unprotected run produced exactly 10 double-bookings because HikariCP's default pool holds **10 connections**. Only 10 transactions could run at the same moment, and all 10 read `AVAILABLE` before any committed.

### The three fixes

**1. Unique constraint.** `bookings.seat_id` is `UNIQUE`. The database rejects the second insert. This is simple and always correct, but losers do all their work before failing.

**2. Pessimistic locking.** `@Lock(PESSIMISTIC_WRITE)` generates `SELECT ... FOR UPDATE`. Competing requests wait for the row lock, then see `BOOKED` and are rejected cleanly. It is safe, but waiting requests hold database connections.

**3. Optimistic locking.** A `@Version` column on `Seat`. Hibernate runs `UPDATE ... WHERE id=? AND version=?`, and if another transaction changed the row first, zero rows match and an `OptimisticLockingFailureException` is thrown. It performs well when conflicts are rare, and wastes work when many users fight over one row.

The booking strategy used by the endpoint is set in `BookingController` (currently pessimistic).

### A second bug: the lost update

The original code updated the event's seat counter in Java:

```java
event.setAvailableSeats(event.getAvailableSeats() - 1);
```

Two requests booking *different* seats could both read `20` and both write `19`, losing one decrement. The fix is to let the database do the arithmetic atomically:

```sql
UPDATE events SET available_seats = available_seats - 1
WHERE id = ? AND available_seats > 0
```

---

## Key learnings

- **`@Transactional` does not prevent race conditions.** Each transaction can be internally consistent while the combination is not.
- **`synchronized` does not protect a `@Transactional` method.** Spring commits *after* the method returns, so the lock is released before the data is committed. It also does nothing across multiple server instances.
- **The connection pool is a concurrency limit.** A pool of 10 capped how many transactions could race at once.
- **Database constraints are the last line of defense.** Application-level checks can be bypassed by timing, but constraints cannot.
- **Read-modify-write in application code causes lost updates.** Push the arithmetic into a single SQL statement.
- **Pessimistic vs optimistic is a trade-off,** not a winner: it depends on how often requests conflict.

---

## Project structure

```
src/main/java/com/flashqueue/flashqueue/
├── config/        # SecurityConfig, JwtService, JwtAuthFilter
├── controller/    # AuthController, EventController, BookingController
├── dto/           # Request and response records
├── entity/        # User, Event, Seat, Booking, enums
├── exception/     # Custom exceptions and GlobalExceptionHandler
├── repository/    # Spring Data JPA repositories
└── service/       # AuthService, EventService, BookingService
src/test/java/...  # OversellTest (concurrency experiment)
docker-compose.yml # PostgreSQL
```

---

## Future improvements

This project stops at correct, measured database-level concurrency control. Natural next steps:

- **Redis gatekeeper.** Use Lua scripts to atomically check stock and place a seat hold with a TTL, so most losing requests never reach PostgreSQL. The database stays the source of truth.
- **Seat holds with expiry.** Hold a seat for N minutes while the user pays, then release it automatically.
- **Idempotency keys** so retries and double-clicks cannot create duplicate bookings.
- **Rate limiting** (token bucket) against bots and abuse.
- **Async processing** with Kafka or RabbitMQ and a virtual waiting queue.
- **Load testing** with k6 or JMeter, including a connection-pool size experiment and Java virtual threads.
- **Testcontainers** so tests run against a throwaway database.
- **Swagger/OpenAPI** documentation and **Micrometer + Prometheus + Grafana** metrics.

---

## Author

**Sahil Thombre**

Built as a hands-on project to learn Spring Boot, Spring Security, JPA, transactions, and concurrency control.