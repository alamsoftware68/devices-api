# Devices API

A REST API to create, update, fetch and delete devices, built with Java 21 and Spring Boot.
Data is stored in MySQL and the whole application runs with Docker Compose.

## Tech stack

- Java 21, Spring Boot 4, Maven (wrapper included)
- Spring Web, Spring Data JPA (Hibernate), Bean Validation
- MySQL 8.4
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito, Testcontainers
- Docker, Docker Compose

## How to run

### Option 1: Docker Compose (recommended)

Requirements: Docker

```bash
docker compose up -d --build
```

This starts MySQL and the application. The app waits until MySQL is healthy.

| What | URL |
|---|---|
| API | http://localhost:8080/api/v1/devices |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI spec | http://localhost:8080/v3/api-docs |
| Health check | http://localhost:8080/actuator/health |

Stop everything:

```bash
docker compose down        # keeps the data
docker compose down -v     # also removes the database volume
```

### Option 2: Run locally (for development)

Requirements: Java 21, Docker (only for MySQL)

```bash
docker compose up -d mysql
./mvnw spring-boot:run
```

On Windows use `.\mvnw` instead of `./mvnw`.

The app connects to MySQL on `localhost:3307`. Connection settings can be overridden with the
environment variables `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.

## How to run the tests

Requirements: Docker must be running (integration tests start a MySQL container with Testcontainers).

```bash
./mvnw test
```

- **Unit tests** (`DeviceServiceTest`): business rules in the service layer, with the repository mocked by Mockito.
- **Integration tests** (`DeviceApiIntegrationTest`): the full API (HTTP → service → repository) against a real MySQL 8.4 container.

## API

Base path: `/api/v1/devices`

| Method | Endpoint | Description | Success |
|---|---|---|---|
| POST | `/api/v1/devices` | Create a device | 201 + `Location` header |
| GET | `/api/v1/devices/{id}` | Get a single device | 200 |
| GET | `/api/v1/devices` | List devices (paginated) | 200 |
| GET | `/api/v1/devices?brand=Apple` | List devices by brand | 200 |
| GET | `/api/v1/devices?state=IN_USE` | List devices by state | 200 |
| PUT | `/api/v1/devices/{id}` | Full update (all fields required) | 200 |
| PATCH | `/api/v1/devices/{id}` | Partial update (only sent fields change) | 200 |
| DELETE | `/api/v1/devices/{id}` | Delete a device | 204 |

Device states: `AVAILABLE`, `IN_USE`, `INACTIVE`

Pagination and sorting: `?page=0&size=20&sort=name,asc` (default page size 20, max 100).
Filters can be combined: `?brand=Apple&state=IN_USE`.

### Examples

Create a device:

```bash
curl -X POST http://localhost:8080/api/v1/devices \
  -H "Content-Type: application/json" \
  -d '{"name": "iPhone 15", "brand": "Apple", "state": "AVAILABLE"}'
```

Response (201):

```json
{
  "id": 1,
  "name": "iPhone 15",
  "brand": "Apple",
  "state": "AVAILABLE",
  "creationTime": "2026-12-19T10:52:06.765608Z"
}
```

Change only the state:

```bash
curl -X PATCH http://localhost:8080/api/v1/devices/1 \
  -H "Content-Type: application/json" \
  -d '{"state": "IN_USE"}'
```

List Apple devices that are in use:

```bash
curl "http://localhost:8080/api/v1/devices?brand=Apple&state=IN_USE"
```

### Postman collection

A Postman collection with all endpoints is included in
`postman/DeviceAPI.postman_collection.json`.

Import it in Postman via **Import → select the file**, start the application, and send the requests.

### Error responses

Errors are returned in the standard ProblemDetail format (RFC 9457):

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Device with id 1 is in use and cannot be deleted",
  "instance": "/api/v1/devices/1"
}
```

| Status | When |
|---|---|
| 400 | Invalid input (validation errors include the failing fields) |
| 404 | Device not found |
| 409 | Business rule violated, or the device was modified by another request |

## Business rules

- **Creation time cannot be updated.** It is set by the server when the device is created. It is not part of
  any request DTO, so a value sent by a client is ignored, and the database column is not updatable.
- **Name and brand cannot be updated while the device is in use** (409). The check uses the device's current
  state, so a device in use must first be released (state change) before it can be renamed. Changing only
  the state of a device in use is allowed.
- **Devices in use cannot be deleted** (409).

## Design decisions

- **Layered structure:** controller → service → repository. The API uses DTOs (Java records), so the
  entity is never exposed directly.
- **One list endpoint with optional filters** (`brand`, `state`) instead of separate endpoints for each filter.
- **Pagination** on all list results to keep responses and queries small.
- **Indexes** on `brand` and `state`, because these are the filter columns.
- **Case-insensitive brand search** comes from MySQL's default collation, so a plain `WHERE brand = ?` is
  used and the index still works (no `UPPER()` on the column).
- **Optimistic locking** (`@Version`): if two requests update the same device at the same time, the second
  one gets a 409 instead of silently overwriting the first.
- **Central error handling** with `@RestControllerAdvice`, so controllers contain no try/catch.
- **Docker:** multi-stage build (the final image contains only the JRE and the jar) and the app runs as a
  non-root user.

## Known limitations

- The database schema is created by Hibernate (`ddl-auto=update`) instead of versioned migrations.
- No authentication or authorization.
- The error message for malformed JSON is generic and does not list the exact invalid field.
- The database credentials in `docker-compose.yml` are for local development only.

## Future improvements

- Use Flyway or Liquibase for versioned database migrations.
- Add authentication and authorization (for example OAuth2 / JWT).
- Add a CI pipeline (build, tests, Docker image).
- Use a smaller runtime image (Alpine-based JRE).
- More descriptive error messages for invalid request bodies.
- Kubernetes manifests using the Actuator liveness and readiness probes.

