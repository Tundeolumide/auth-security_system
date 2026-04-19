# auth-system

A multi-module Spring Boot project implementing JWT-based authentication and
authorization through a **reusable core library** (`core-security-starter`) consumed
by a **sample application** (`sample-application`).

---

## Modules

| Module | Role |
|--------|------|
| `core-security-starter` | Spring Boot Starter — JWT filter, token utilities, 401/403 handlers, common error format, configuration properties |
| `sample-application`    | Demonstrates the starter; provides login/register + three required endpoints |

---

## Prerequisites

| Tool | Minimum version |
|------|----------------|
| JDK  | 17             |
| Maven | 3.9+          |

---

## Build & Run

### 1. Clone / extract

```bash
unzip auth-system.zip   # or: git clone <repo>
cd auth-system
```

### 2. Build everything from the root

```bash
# Compiles both modules, runs all tests, installs the starter into the local Maven cache
mvn clean install
```

### 3. Run the sample application

```bash
cd sample-application
mvn spring-boot:run
```

The server starts on **http://localhost:8080**.

On startup, two demo users are seeded automatically:

| Username | Password     | Roles                   |
|----------|-------------|-------------------------|
| `user`   | `password123` | `ROLE_USER`           |
| `admin`  | `admin123`   | `ROLE_USER`, `ROLE_ADMIN` |

---

## Endpoints

### Public (no auth)

```
GET /api/public/health
```

### Authentication

```
POST /api/auth/register      — create account
POST /api/auth/login         — returns JWT
```

### Authenticated (any valid token)

```
GET /api/user/me
```

### Admin only (`ROLE_ADMIN`)

```
GET /api/admin/users
```

---

## Example Requests (curl)

### Health check
```bash
curl http://localhost:8080/api/public/health
```

Response:
```json
{
  "status": "UP",
  "timestamp": "2024-01-01T12:00:00Z",
  "service": "sample-application"
}
```

---

### Login
```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"password123"}'
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "userId": "550e8400-...",
  "username": "user",
  "roles": ["ROLE_USER"]
}
```

---

### Get current user profile
```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"password123"}' | jq -r .token)

curl http://localhost:8080/api/user/me \
  -H "Authorization: Bearer $TOKEN"
```

---

### Admin — list all users
```bash
ADMIN_TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r .token)

curl http://localhost:8080/api/admin/users \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

---

### Register a new user
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"alicepass1"}'
# → 201 Created
```

---

## Running the Tests

```bash
# From the repo root — runs all unit + integration tests
mvn test

# Starter unit tests only
mvn test -pl core-security-starter

# Application integration tests only
mvn test -pl sample-application
```

---

## Configuration Reference

All JWT settings live under the `security.jwt` namespace and can be overridden in `application.yml`:

```yaml
security:
  jwt:
    secret: "<base64-encoded-256-bit-key>"   # REQUIRED in production
    expiration-ms: 3600000                   # 1 hour (default)
    issuer: my-service
    token-header: Authorization
    token-prefix: "Bearer "
```

Generate a production-grade secret:
```bash
openssl rand -base64 32
```

---

## Architecture & Design Decisions

### Module boundaries

All cross-cutting concerns (JWT filter, entry points, error format, properties) live
exclusively in `core-security-starter`. The sample application contains only
application-specific code: JPA entities, services, controllers, and the data seeder.

### Auto-configuration

`SecurityAutoConfiguration` is registered via
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`
(the Spring Boot 3 mechanism). Every bean is `@ConditionalOnMissingBean`, so a
consumer can replace any individual piece without disabling the entire starter.

### Stateless sessions

`SessionCreationPolicy.STATELESS` is set unconditionally. The starter is designed
for REST APIs; it does not support cookie-based sessions.

### Two-layer access control

Admin routes are locked at the URL level inside `SecurityAutoConfiguration` **and**
at the method level with `@PreAuthorize` in `AdminController`. The URL rule is the
outer guard; the annotation is the inner, code-visible contract.

### Error responses

Both the JWT filter path (401/403 from Spring Security callbacks) and the controller
advice path share the same `ErrorResponse` DTO from the starter, guaranteeing a
consistent wire format regardless of where the error originates.

### Token key handling

`JwtService` accepts plain-text or Base64-encoded secrets and pads short keys to the
HMAC-SHA256 minimum (256 bits). This eases local development while still working
correctly with properly generated production keys.

### Trade-offs

| Decision | Trade-off |
|----------|-----------|
| H2 in-memory DB | Zero-config for the demo; replace with a real datasource for production |
| Single-secret HMAC-SHA256 | Simple to configure; RS256 with a key pair would be more suitable for multi-service token verification |
| `admin` flag in register endpoint | Convenient for the demo; this must be removed or admin-gated before going to production |
| No refresh tokens | Reduces complexity for the assessment scope; a production system needs refresh + revocation |

---

## H2 Console (dev only)

Available at **http://localhost:8080/h2-console**

- JDBC URL: `jdbc:h2:mem:authdb`
- Username: `sa`
- Password: *(empty)*
