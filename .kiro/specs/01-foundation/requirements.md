# Foundation Specification - Requirements

## Overview
Establish the complete project foundation including backend (Spring Boot), frontend (React/Vite), database (PostgreSQL), infrastructure (Docker Compose), and development tooling. This specification covers the minimal viable foundation to start implementing business features.

---

## Functional Requirements

### REQ-F-01: Project Structure
The system shall provide a modular monolith backend structure with clear module boundaries and a feature-based frontend structure.

**Acceptance Criteria:**
- AC-F-01-01: Backend follows package structure `com.consultflow.shared`, `com.consultflow.<module>.<layer>`
- AC-F-01-02: Frontend follows structure `src/features/<module>`, `src/components`, `src/hooks`, `src/services/api`
- AC-F-01-03: Shared kernel module exists for cross-cutting concerns
- AC-F-01-04: ArchUnit tests enforce module boundaries

### REQ-F-02: Build Configuration
The system shall provide reproducible builds with pinned dependencies for both backend and frontend.

**Acceptance Criteria:**
- AC-F-02-01: Maven `pom.xml` with Spring Boot 3.2.x, Java 21, all dependencies version-pinned
- AC-F-02-02: Frontend `package.json` with React 18, TypeScript 5.3, Vite 5, all versions pinned
- AC-F-02-03: No SNAPSHOT dependencies in production configuration
- AC-F-02-04: Maven wrapper and npm lockfile committed

### REQ-F-03: Application Startup
The system shall start successfully with all core components initialized.

**Acceptance Criteria:**
- AC-F-03-01: Spring Boot application starts on port 8080
- AC-F-03-02: React dev server starts on port 5173
- AC-F-03-03: Health endpoint `/actuator/health` returns UP
- AC-F-03-04: OpenAPI spec available at `/v3/api-docs`
- AC-F-03-05: Swagger UI accessible at `/swagger-ui.html`

### REQ-F-04: Database Configuration
The system shall connect to PostgreSQL with Flyway migrations applied automatically.

**Acceptance Criteria:**
- AC-F-04-01: PostgreSQL 16 container starts via Docker Compose
- AC-F-04-02: Flyway applies migrations on startup
- AC-F-04-03: Hibernate DDL mode set to `validate`
- AC-F-04-04: Connection pool (HikariCP) configured with appropriate limits
- AC-F-04-05: Testcontainers configuration for integration tests

### REQ-F-05: Infrastructure Stack
The system shall provide a complete local development stack via Docker Compose.

**Acceptance Criteria:**
- AC-F-05-01: `docker-compose.yml` with postgres, rustfs, mailpit, backend, frontend
- AC-F-05-02: Services accessible on documented ports
- AC-F-05-03: Health checks for all services
- AC-F-05-04: Persistent volumes for postgres and rustfs data
- AC-F-05-05: `.env.example` with all required environment variables

### REQ-F-06: Global Exception Handling
The system shall return consistent RFC 9457 Problem Details for all errors.

**Acceptance Criteria:**
- AC-F-06-01: `@RestControllerAdvice` handles all exception types
- AC-F-06-02: Responses use `application/problem+json` media type
- AC-F-06-03: Error responses include: type, title, status, detail, instance, correlationId
- AC-F-06-04: No stack traces or internal details leaked to client
- AC-F-06-05: Business exceptions map to 400, NotFound to 404, Unauthorized to 403, Conflict to 409

### REQ-F-07: Logging & Correlation IDs
The system shall produce structured JSON logs with correlation IDs.

**Acceptance Criteria:**
- AC-F-07-01: Logback configured with Logstash JSON encoder
- AC-F-07-02: Correlation ID extracted from `X-Correlation-ID` header or generated
- AC-F-07-03: Correlation ID added to MDC for all log statements in request
- AC-F-07-04: Correlation ID returned in response header `X-Correlation-ID`
- AC-F-07-05: Log level configurable via environment/profile

### REQ-F-08: OpenAPI Documentation
The system shall provide complete OpenAPI 3.1 specification with security schemas.

**Acceptance Criteria:**
- AC-F-08-01: SpringDoc configured with API info (title, version, description)
- AC-F-08-02: JWT Bearer authentication scheme documented
- AC-F-08-03: All endpoints annotated with `@Operation`, `@ApiResponse`
- AC-F-08-04: DTOs annotated with `@Schema`
- AC-F-08-05: Spec accessible at `/v3/api-docs.yaml` and `/v3/api-docs.json`

### REQ-F-09: Health & Observability
The system shall provide Kubernetes-ready health checks and metrics.

**Acceptance Criteria:**
- AC-F-09-01: Liveness probe at `/actuator/health/liveness`
- AC-F-09-02: Readiness probe at `/actuator/health/readiness` (checks DB, RustFS)
- AC-F-09-03: Micrometer Prometheus metrics at `/actuator/prometheus`
- AC-F-09-04: JVM, HTTP, DB pool, cache metrics exposed
- AC-F-09-05: Info endpoint with build version, git commit

### REQ-F-10: Security Foundation
The system shall configure Spring Security with JWT authentication foundation.

**Acceptance Criteria:**
- AC-F-10-01: SecurityFilterChain configured for stateless JWT authentication
- AC-F-10-02: Public endpoints: `/api/v1/auth/**`, `/actuator/health/**`, `/v3/api-docs/**`, `/swagger-ui/**`
- AC-F-10-03: CORS configured for frontend origin
- AC-F-10-04: CSRF disabled for stateless API, enabled for form login (if used)
- AC-F-10-05: Security headers: CSP, HSTS, X-Frame-Options, Referrer-Policy

### REQ-F-11: Automated Testing Foundation
The system shall have test infrastructure configured and passing baseline tests.

**Acceptance Criteria:**
- AC-F-11-01: JUnit 5, Mockito, AssertJ configured
- AC-F-11-02: Testcontainers PostgreSQL for integration tests
- AC-F-11-03: ArchUnit tests for architecture rules
- AC-F-11-04: Frontend: Vitest, React Testing Library, Playwright configured
- AC-F-11-05: CI pipeline runs all tests on push/PR

### REQ-F-12: Code Quality Tooling
The system shall enforce code quality via automated tooling.

**Acceptance Criteria:**
- AC-F-12-01: SpotBugs + FindSecBugs in Maven build
- AC-F-12-02: Checkstyle with Google Java Format style
- AC-F-12-03: ESLint + Prettier + TypeScript strict mode for frontend
- AC-F-12-04: Pre-commit hooks via Husky (optional but recommended)
- AC-F-12-05: Dependency check (OWASP) in CI

---

## Non-Functional Requirements

### NFR-F-01: Startup Time
Backend shall start in < 30 seconds, Frontend dev server in < 10 seconds.

### NFR-F-02: Resource Usage
Docker Compose stack shall run within 4GB RAM on development machine.

### NFR-F-03: Developer Experience
New developer shall be able to run `docker-compose up` and `npm install` + `mvn spring-boot:run` to have working environment in < 5 minutes.

### NFR-F-04: Portability
No hardcoded paths, all configuration via environment variables.

---

## Dependencies
- None (this is the first specification)

---

## Out of Scope
- Business domain modules (identity, CRM, projects, etc.)
- Authentication implementation (JWT tokens, refresh rotation)
- User management UI
- Any business feature implementation