# Desk Booking API

A backend service that lets employees reserve desks across several office locations.
Built as a technical challenge with a focus on clean API design, solid data modeling,
validation, error handling and testability.

**Tech stack:** Java 21 · Spring Boot 3.5 · Spring Data JPA · PostgreSQL 17 · Flyway · Bean Validation · springdoc OpenAPI (Swagger UI) · JUnit 5 · Mockito · MockMvc

---

## Table of contents

1. [What it does](#1-what-it-does)
2. [User stories and endpoints](#2-user-stories-and-endpoints)
3. [Getting started](#3-getting-started)
4. [API reference](#4-api-reference)
5. [Architecture overview](#5-architecture-overview)
6. [Data model](#6-data-model)
7. [Key design decisions](#7-key-design-decisions)
8. [Business rules](#8-business-rules)
9. [Error handling](#9-error-handling)
10. [Testing](#10-testing)
11. [Assumptions](#11-assumptions)
12. [Possible improvements](#12-possible-improvements)
13. [AI usage](#13-ai-usage)

---

## 1. What it does

A company runs several office locations. Each location has a number of desks, and each
desk can have features such as a height-adjustable table, dual monitors or a quiet area.

An employee can:

- search available desks by location, date and features (paginated),
- view the full details of a single desk,
- reserve a desk for a specific day,
- list their own reservations (paginated),
- cancel one of their own reservations.

Two core booking rules are enforced **at the database level**, not only in application code:

- a desk can be reserved by only **one** person per day,
- a user can hold only **one** reservation per day.

Authentication is intentionally out of scope. The current user is identified through the
`X-User-Id` request header, exactly as described in the challenge.

---

## 2. User stories and endpoints

| Story | Description | Endpoint |
|-------|-------------|----------|
| US-001 | Search available desks (filter + pagination) | `GET /api/desks` |
| US-002 | View desk details | `GET /api/desks/{id}` |
| US-003 | Reserve a desk | `POST /api/reservations` |
| US-004 | List my reservations | `GET /api/reservations` |
| US-005 | Cancel my reservation | `PATCH /api/reservations/{id}/cancel` |
| (support) | List office locations | `GET /api/locations` |

---

## 3. Getting started

### Prerequisites

- **JDK 21**
- One of:
  - **Docker** (recommended — starts PostgreSQL for you), or
  - a local **PostgreSQL 17** instance.

The Maven Wrapper (`mvnw` / `mvnw.cmd`) is included, so a separate Maven installation is not required.

### Option A — Docker Compose (recommended)

This is the simplest path. It starts a PostgreSQL container that matches the
application's default connection settings.

```bash
# 1. Start PostgreSQL (database + user are created automatically)
docker compose up -d

# 2. Run the tests
./mvnw clean test            # Windows: .\mvnw.cmd clean test

# 3. Start the application
./mvnw spring-boot:run       # Windows: .\mvnw.cmd spring-boot:run
```

On startup, **Flyway** automatically creates the schema and inserts the seed data
(3 locations, 12 desks, their features). No manual SQL is needed.

Once running:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

To stop and remove the database container (including its data):

```bash
docker compose down -v
```
### Option B — existing local PostgreSQL

If you prefer to use a PostgreSQL instance you already run, create a database and a user
that match the defaults below (or override them with environment variables — see
[Configuration](#configuration)):

```sql
CREATE USER desk_booking_user WITH PASSWORD 'desk_booking_password';
CREATE DATABASE desk_booking OWNER desk_booking_user;
```

> Flyway creates the **tables, indexes, constraints and seed data**.
> It does **not** create the database or the user — that is the one-time step above
> (or it is handled for you by Docker Compose).

If your PostgreSQL setup still reports a schema permission error, connect to the
`desk_booking` database as an admin user and run:

```sql
GRANT USAGE, CREATE ON SCHEMA public TO desk_booking_user;
```


### Configuration

All connection settings have sensible local-development defaults and can be overridden
with environment variables:

| Variable | Default | Purpose |
|----------|---------|---------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/desk_booking` | JDBC URL |
| `DB_USERNAME` | `desk_booking_user` | Database user |
| `DB_PASSWORD` | `desk_booking_password` | Database password |

### A note on the tests

The integration tests start the full Spring context and talk to a **real PostgreSQL
database** (they do not use an in-memory database). Make sure PostgreSQL is running
(`docker compose up -d`, or your local instance) before running `mvnw test`. The tests
isolate themselves by using a far-future booking date and cleaning up only their own data
— see [Testing](#10-testing).

---

## 4. API reference

All endpoints are documented and explorable in Swagger UI. A short summary:

### `GET /api/locations`

Returns all office locations, sorted by name.

```bash
curl http://localhost:8080/api/locations
```

### `GET /api/desks` — search available desks (US-001)

Returns active desks that are available on the requested date. A desk is unavailable if it
already has an **active** reservation for that date.

| Query parameter | Required | Notes |
|-----------------|----------|-------|
| `date` | yes | ISO date, today or in the future |
| `locationId` | no | restrict to one location |
| `features` | no | repeatable; a desk must contain **all** requested features |
| `page` | no | default `0` |
| `size` | no | default `20`, range `1–100` |

```bash
curl "http://localhost:8080/api/desks?date=2026-07-01&locationId=1&features=DUAL_MONITOR&features=QUIET_AREA&page=0&size=20"
```

### `GET /api/desks/{id}` — desk details (US-002)

Returns one desk with its location and features. Responds with `404 Not Found` if the desk
does not exist.

```bash
curl http://localhost:8080/api/desks/1
```

### `POST /api/reservations` — reserve a desk (US-003)

Creates an active reservation for the current user.

```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "X-User-Id: serhii" \
  -H "Content-Type: application/json" \
  -d '{"deskId": 1, "bookingDate": "2026-07-01"}'
```

Returns `201 Created`. Possible errors: `400` (invalid input), `404` (desk not found),
`409` (desk already taken, or user already has a reservation that day).

### `GET /api/reservations` — my reservations (US-004)

Returns reservations that belong to the current user (paginated). Can be filtered by status.

```bash
curl "http://localhost:8080/api/reservations?status=ACTIVE&page=0&size=20" \
  -H "X-User-Id: serhii"
```

### `PATCH /api/reservations/{id}/cancel` — cancel a reservation (US-005)

Cancels one active reservation owned by the current user. The reservation is **not deleted**;
its status changes from `ACTIVE` to `CANCELLED`. Past reservations cannot be cancelled.

```bash
curl -X PATCH http://localhost:8080/api/reservations/1/cancel \
  -H "X-User-Id: serhii"
```

### Manual demo flow

A simple way to verify the main business flow manually is:

1. Open Swagger UI at `http://localhost:8080/swagger-ui.html`.
2. Call `GET /api/locations` to see the seeded office locations.
3. Call `GET /api/desks?date=2099-12-30` to list available desks for a future date.
4. Call `GET /api/desks?date=2099-12-30&features=DUAL_MONITOR&features=QUIET_AREA` to verify that feature filtering uses AND semantics.
5. Create a reservation with `POST /api/reservations` and the `X-User-Id` header.
6. Call `GET /api/desks?date=2099-12-30` again and verify that the reserved desk is no longer available.
7. Try to reserve the same desk/date again and verify the `409 Conflict` response.
8. Call `GET /api/reservations?status=ACTIVE` to list the current user's active reservations.
9. Cancel the reservation with `PATCH /api/reservations/{id}/cancel`.
10. Call `GET /api/desks?date=2099-12-30` again and verify that the desk is available again.

This flow demonstrates the main user stories, the availability logic, conflict handling, soft cancellation and the fact that cancelled reservations no longer block desks.



---

## 5. Architecture overview

The service follows a classic, layered Spring Boot architecture. Each HTTP request flows
through clearly separated responsibilities:

```
HTTP request
    │
    ▼
Controller        – maps HTTP, validates input, returns DTOs
    │
    ▼
Service           – business rules and transactions
    │
    ▼
Repository        – data access (Spring Data JPA)
    │
    ▼
PostgreSQL        – source of truth (schema + constraints via Flyway)
    │
    ▼
HTTP response (DTO / error)
```

Cross-cutting concerns live in a dedicated `common` package:

- a single `GlobalExceptionHandler` (`@RestControllerAdvice`) that turns exceptions into a
  consistent `ApiErrorResponse`,
- a generic `PageResponse<T>` that gives pagination a stable, well-documented JSON shape.

### Package structure (package-by-feature)

Code is grouped by **domain area** rather than by technical type. Everything related to a
concept lives together, which keeps the project easy to navigate and to talk through.

```
com.serhiihonchar.deskbooking
│
├── DeskBookingChallengeApplication.java
│
├── location/
│   ├── Location.java                 (entity)
│   ├── LocationRepository.java
│   ├── LocationService.java
│   ├── LocationController.java
│   └── dto/LocationResponse.java
│
├── desk/
│   ├── Desk.java                     (entity)
│   ├── DeskFeature.java              (enum)
│   ├── DeskRepository.java
│   ├── DeskService.java
│   ├── DeskController.java
│   └── dto/DeskResponse.java
│
├── reservation/
│   ├── Reservation.java              (entity)
│   ├── ReservationStatus.java        (enum)
│   ├── ReservationRepository.java
│   ├── ReservationService.java
│   ├── ReservationController.java
│   └── dto/CreateReservationRequest.java, ReservationResponse.java
│
└── common/
    ├── dto/PageResponse.java
    └── exception/
        ├── ApiErrorResponse.java
        ├── GlobalExceptionHandler.java
        ├── ResourceNotFoundException.java
        └── ConflictException.java
```

---

## 6. Data model

```
locations 1 ──────< desks 1 ──────< reservations
                      │
                      └──────< desk_features
```

| Table | Purpose | Notable columns / rules |
|-------|---------|-------------------------|
| `locations` | Office locations | `name` unique |
| `desks` | Desks, each belonging to one location | `code` unique, `active` flag |
| `desk_features` | Features of a desk (value collection) | `CHECK` limits values to the known feature set |
| `reservations` | Bookings | `status` (`ACTIVE` / `CANCELLED`), `created_at`, `cancelled_at` |

### The most important part: partial unique indexes

The two core booking rules are enforced directly in PostgreSQL using **partial unique
indexes** that only apply to active reservations:

```sql
CREATE UNIQUE INDEX uk_reservations_active_desk_date
    ON reservations (desk_id, booking_date)
    WHERE status = 'ACTIVE';

CREATE UNIQUE INDEX uk_reservations_active_user_date
    ON reservations (user_id, booking_date)
    WHERE status = 'ACTIVE';
```

Why partial (`WHERE status = 'ACTIVE'`)? Because a **cancelled** reservation must free the
desk again. A full unique constraint would block that desk/date pair forever, even after a
cancellation. The partial index keeps the rule strict for active bookings while letting a
desk be re-booked once the previous reservation is cancelled.

A `CHECK` constraint also keeps `status` and `cancelled_at` consistent
(`ACTIVE ⇒ cancelled_at IS NULL`, `CANCELLED ⇒ cancelled_at IS NOT NULL`), so the data
cannot end up in an invalid state even through direct SQL.

The schema and seed data are versioned as Flyway migrations:

- `V1__create_initial_schema.sql`
- `V2__insert_initial_data.sql`

Hibernate runs with `ddl-auto=validate`, so Flyway owns the schema and Hibernate only
verifies that the entities match the tables on startup.

---

## 7. Key design decisions

This section documents the reasoning behind the main choices (the
"Nachvollziehbarkeit der Entscheidungen" the challenge asks for).

**PostgreSQL + Flyway instead of an in-memory database.**
The schema is treated as code: versioned migrations, real constraints, behaviour close to
production. Trade-off: the reviewer needs Docker or a local PostgreSQL — mitigated by the
included `docker-compose.yml`.

**`ddl-auto=validate`.**
Flyway is the single owner of the schema. Hibernate only validates entity-to-table mapping
at startup, which catches drift early instead of silently changing tables.

**Booking rules enforced at the database level.**
The partial unique indexes make double-booking physically impossible, even under concurrent
requests. The application checks are for clean, user-friendly error messages; the database
is the final guarantee.

**Defense-in-depth conflict handling.**
Reservation creation first runs explicit `exists(...)` checks that return a specific `409`
with a clear message. It then calls `saveAndFlush` and catches
`DataIntegrityViolationException`. Two parallel requests can both pass the `exists` check,
but only one survives the unique index — the catch block translates that race into the same
`409`.

**Soft cancellation via `PATCH`, not a hard `DELETE`.**
Cancelling is a state transition (`ACTIVE → CANCELLED`), not a physical deletion. This keeps
booking history, makes the partial-index logic possible, and models the domain more
honestly. `PATCH /{id}/cancel` expresses "change this resource's state" better than `DELETE`.

**Ownership checked in the query.**
A user can only cancel their own reservation. Instead of loading a reservation and then
comparing the owner in code, the query filters by `id` **and** `userId`
(`findByIdAndUserIdWithDetails`). If the reservation is not the caller's, the query simply
returns nothing → `404`. The rule is harder to bypass this way.

**Fetch strategy tuned to avoid N+1 without breaking pagination.**
The desk search maps each desk to a DTO, which touches its `location` (to-one) and
`features` (collection). To keep this efficient:
- `location` is loaded with `JOIN FETCH` (a to-one join does not multiply rows, so SQL-level
  pagination stays correct);
- `features` is loaded lazily with `@BatchSize`, which fetches all desks' features for the
  current page in a single `IN`/`ANY` query.

A `JOIN FETCH` on the `features` collection was deliberately **avoided**, because combining a
collection fetch with pagination forces Hibernate to paginate in memory (the
`HHH90003004` warning). The result is roughly 3 queries per search page instead of one per
desk.

**Custom `PageResponse<T>` instead of returning Spring's `Page`.**
Spring's `PageImpl` carries framework internals and its JSON shape is not guaranteed to be
stable across versions (Spring Boot itself warns about serializing it directly). A small
`PageResponse` record exposes only the fields a client needs and gives the API a stable,
documented contract.

**DTOs everywhere, entities never leave the service layer.**
Requests and responses are immutable Java `record`s with static `from(...)` factory methods.
This decouples the API contract from the persistence model and avoids accidental lazy-loading
during serialization (`spring.jpa.open-in-view=false`).

**Enums for closed value sets.**
`DeskFeature` and `ReservationStatus` are enums, mirrored by database `CHECK` constraints, so
invalid values are impossible in both Java and SQL.

**UTC timestamps.**
`created_at` / `cancelled_at` are stored as `timestamptz` and Hibernate is configured with a
UTC JDBC timezone, so timestamps are unambiguous regardless of server timezone.

---

## 8. Business rules

- A desk is **available** for a date when it is `active` **and** has no `ACTIVE` reservation
  for that date. Cancelled reservations never block availability.
- Reserving requires the desk to exist and be active; otherwise `404` / `409`.
- A user may hold at most **one** active reservation per day.
- A desk may have at most **one** active reservation per day.
- Conflicts are reported with `409 Conflict` and a descriptive message.
- A reservation can be created only for **today or a future date**.
- Only the **owner** can cancel a reservation, and **past** reservations cannot be changed.

---

## 9. Error handling

All errors are returned through a single `GlobalExceptionHandler` in a consistent shape:

```json
{
  "timestamp": "2026-06-29T10:15:30.123Z",
  "status": 409,
  "error": "Conflict",
  "message": "Desk is already reserved for this date.",
  "path": "/api/reservations",
  "details": []
}
```

| Situation | Status |
|-----------|--------|
| Missing/invalid request parameter, header, body or path variable | `400 Bad Request` |
| Desk or reservation not found | `404 Not Found` |
| Desk already booked / user already has a reservation / past reservation | `409 Conflict` |

Validation failures (e.g. `@FutureOrPresent`, `@Positive`, `@Min`/`@Max`, `@NotBlank`)
collect field-level messages into the `details` array.

---

## 10. Testing

The project follows a test pyramid: many fast unit tests for business logic, plus
integration tests that exercise the whole stack.

**Unit tests** (`DeskServiceTest`, `ReservationServiceTest`) use Mockito to mock the
repositories and verify the service logic in isolation: query routing (with vs. without
feature filter), input normalization, pagination mapping, and every booking rule
(not found, inactive desk, desk conflict, user conflict, race condition, past reservation,
already cancelled).

**Integration tests** (`DeskBookingApiIntegrationTest`) use `@SpringBootTest` +
`MockMvc` to drive real HTTP requests through controller, validation, exception handling,
service, repository and database. They cover, among others:

- `400` when the required `date` parameter is missing,
- `404` for an unknown desk,
- a reservation lifecycle: creating a reservation removes the desk from the available list,
  and cancelling it makes the desk available again,
- `409` when a desk is already reserved,
- "my reservations" returns only the current user's data.

**Test isolation:** integration tests use a far-future booking date (`2099-12-31`) and
clean up only reservations for that date before and after each test. They never touch the
seed data (locations, desks, features), so the development database stays intact.

Run all tests with:

```bash
./mvnw clean test            # Windows: .\mvnw.cmd clean test
```

---

## 11. Assumptions

- **Identity is trusted.** With no authentication in scope, the value of `X-User-Id` is
  taken at face value as the current user.
- **Default credentials are for local development only** and would never be used in a real
  environment.
- **Idempotency is enforced at the data layer.** Repeating an identical reservation request
  cannot create a duplicate: the partial unique indexes guarantee it, and the API responds
  with `409 Conflict`. `GET` endpoints are naturally idempotent, and cancellation is a
  guarded state transition. Request-level idempotency for `POST` (returning the existing
  reservation via an `Idempotency-Key` header) is listed under improvements.
- **"Available" excludes inactive desks.** The `active` flag models a desk that is
  temporarily out of service; such desks are hidden from search and cannot be booked.
- **A booking date is a calendar day.** Reservations are per day, so time-of-day and
  partial-day bookings are out of scope.
- **Today counts as bookable.** `@FutureOrPresent` allows booking for the current day.

---

## 12. Possible improvements

- **Request-level idempotency** for reservation creation via an `Idempotency-Key` header
  (return the existing reservation with `200` instead of `409`).
- **JPA Specifications / Querydsl** if the number of search filters grows, to compose
  filters dynamically and remove the small amount of query duplication in the repository.
- **Testcontainers** for fully isolated integration tests that spin up their own PostgreSQL,
  removing the dependency on a running local/Docker database.
- **Authentication and authorization** (e.g. Spring Security + JWT) to replace the
  `X-User-Id` header.
- **DTO projection queries** for very large datasets, fetching only the fields the response
  needs in a single query.
- **A minimal frontend** (the optional bonus): list, filter, reserve, view and cancel.
- **Operational hardening**: rate limiting, request logging/tracing, and metrics.

---

## 13. AI usage

AI tools were used as allowed and encouraged by the challenge. They supported design and
review; every decision was understood, verified and committed deliberately.

### Tools used

### Tools used

* **ChatGPT (OpenAI)** — used as the main AI assistant throughout the project:
to break the challenge down into an incremental commit-by-commit plan, discuss architecture and data modeling, review implementation details, reason about SQL queries and fetch plans, refine README wording and validate design decisions.

* **Claude (Anthropic)** — used as an additional supporting tool to cross-check ideas, review selected parts of the plan and compare alternative implementation approaches.


### Helpful prompts

- *"Explain this challenge step by step, then break it into a clean commit-by-commit plan."*
- *"How should I model the two booking rules at the database level?"*
- *"Review my desk search query — is there an N+1 problem, and how do I fix it without
  breaking pagination?"*
- *"What are the trade-offs between an in-memory database and PostgreSQL for this challenge?"*

### Deliberately rejected suggestions

- **In-memory database (H2):** rejected in favour of PostgreSQL + Flyway, to keep the schema
  versioned and the behaviour close to production. The reviewer cost (needing a database) was
  mitigated with `docker-compose.yml`.
- **`JOIN FETCH` on the `features` collection:** rejected because a collection fetch combined
  with pagination forces in-memory pagination; `@BatchSize` was used instead.
- **JPA Specifications / Criteria API:** not adopted for this scope — explicit, readable JPQL
  queries were preferred, with Specifications noted as a future improvement.
- **Testcontainers:** deferred to keep the scope and timeline focused; integration tests run
  against the local/Docker PostgreSQL with isolated test data instead.
- **Treating a repeated `POST` as idempotent (returning the existing reservation):** rejected
  in favour of returning `409 Conflict` backed by the unique indexes; an `Idempotency-Key`
  approach is documented as an improvement.

---

## Development approach

The project was built incrementally with small, focused commits using the
Conventional Commits style (`feat:`, `fix:`, `test:`, `chore:`, `perf:`, `docs:`). The
history is meant to read as a clear story: schema and seed → domain model → endpoints
(one user story at a time) → a performance pass on the search fetch plan → tests →
documentation.
