# Foundation Specification - Tasks

## Task Overview
Implement the complete project foundation following the exact sequence defined in the development workflow. Each task must be completed and verified before moving to the next.

---

## Phase 1: Repository Structure & Build Configuration

### TASK-F-01: Create Backend Project Structure
- **Description**: Create Maven multi-module structure with shared kernel and module placeholders
- **Dependencies**: None
- **Acceptance**: AC-F-01-01, AC-F-01-03
- **Verification**: `mvn compile` succeeds, package structure matches design
- **Files**:
  - `consultflow-backend/pom.xml`
  - `consultflow-backend/src/main/java/com/consultflow/ConsultFlowApplication.java`
  - `consultflow-backend/src/main/java/com/consultflow/shared/` (all subpackages)
  - `consultflow-backend/src/main/java/com/consultflow/identity/` (placeholder)
  - `consultflow-backend/src/main/java/com/consultflow/organization/` (placeholder)
  - ... all module placeholders per architecture.md

### TASK-F-02: Configure Maven Dependencies & Properties
- **Description**: Define all pinned dependency versions in pom.xml with Spring Boot BOM
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-02-01, AC-F-02-03
- **Verification**: `mvn dependency:tree` shows no SNAPSHOT, all versions explicit
- **Files**:
  - `consultflow-backend/pom.xml` (complete with all dependencies from tech-stack.md)

### TASK-F-03: Create Frontend Project Structure
- **Description**: Create Vite + React + TypeScript project with feature-based structure
- **Dependencies**: None
- **Acceptance**: AC-F-01-02
- **Verification**: `npm run build` succeeds, structure matches design
- **Files**:
  - `consultflow-frontend/package.json`
  - `consultflow-frontend/tsconfig.json`, `tsconfig.node.json`
  - `consultflow-frontend/vite.config.ts`
  - `consultflow-frontend/tailwind.config.ts`, `postcss.config.js`
  - `consultflow-frontend/eslint.config.js`, `.prettierrc`
  - `consultflow-frontend/src/` (all directories per design.md)

### TASK-F-04: Configure Frontend Dependencies
- **Description**: Install all pinned dependencies for React, TanStack Query, Tailwind, shadcn/ui, etc.
- **Dependencies**: TASK-F-03
- **Acceptance**: AC-F-02-02, AC-F-02-04
- **Verification**: `npm install` succeeds, `package-lock.json` created, no vulnerabilities
- **Files**:
  - `consultflow-frontend/package.json` (complete with all dependencies from tech-stack.md)

---

## Phase 2: Database & Infrastructure

### TASK-F-05: Create Flyway Migration V1
- **Description**: Write initial schema with all identity/tenancy tables, RLS policies, reference data
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-04-01, AC-F-04-03
- **Verification**: Migration applies cleanly on fresh PostgreSQL
- **Files**:
  - `consultflow-backend/src/main/resources/db/migration/V1__initial_schema.sql`

### TASK-F-06: Configure Application Properties
- **Description**: Create application.yml, application-dev.yml, application-test.yml with all config
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-04-04, AC-F-09-01 to 05
- **Verification**: Application starts with each profile
- **Files**:
  - `consultflow-backend/src/main/resources/application.yml`
  - `consultflow-backend/src/main/resources/application-dev.yml`
  - `consultflow-backend/src/main/resources/application-test.yml`

### TASK-F-07: Configure Logback with JSON & Correlation ID
- **Description**: Create logback-spring.xml with Logstash encoder, MDC correlation ID
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-07-01 to 05
- **Verification**: Logs appear as JSON with correlationId field
- **Files**:
  - `consultflow-backend/src/main/resources/logback-spring.xml`
  - `consultflow-backend/src/main/resources/logback-test.xml`

### TASK-F-08: Create Docker Compose Stack
- **Description**: Write docker-compose.yml with postgres, rustfs, mailpit, backend, frontend
- **Dependencies**: TASK-F-05, TASK-F-06
- **Acceptance**: AC-F-05-01 to 05
- **Verification**: `docker-compose up -d` → all services healthy, ports accessible
- **Files**:
  - `docker-compose.yml`
  - `consultflow-backend/Dockerfile.dev`
  - `consultflow-frontend/Dockerfile.dev`
  - `.env.example`

### TASK-F-09: Create .env.example
- **Description**: Document all required environment variables with development defaults
- **Dependencies**: TASK-F-08
- **Acceptance**: AC-F-05-05
- **Verification**: File exists with all variables referenced in docker-compose and application.yml
- **Files**:
  - `.env.example`

---

## Phase 3: Core Backend Implementation

### TASK-F-10: Implement Shared Kernel Value Objects
- **Description**: Create TenantId, UserId, OrganizationId, CorrelationId records
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-01-01
- **Verification**: Unit tests pass, compilation succeeds
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/domain/valueobject/*.java`

### TASK-F-11: Implement Shared Kernel Exceptions
- **Description**: Create BusinessException hierarchy, ErrorCode enum
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-06-05
- **Verification**: Unit tests for exception mapping
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/domain/exception/*.java`

### TASK-F-12: Implement Domain Event Infrastructure
- **Description**: Create DomainEvent interface, EventPublisher, base AggregateRoot/Entity/ValueObject
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-01-01
- **Verification**: Compilation succeeds
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/domain/event/*.java`
  - `consultflow-backend/src/main/java/com/consultflow/shared/domain/base/*.java`

### TASK-F-13: Implement Tenant Context & Resolution
- **Description**: Create TenantContext (ThreadLocal), TenantResolutionFilter, TenantAwareRepository base
- **Dependencies**: TASK-F-10
- **Acceptance**: AC-F-01-04, AC-F-07-02
- **Verification**: Integration test verifies tenant isolation
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/tenant/*.java`
  - `consultflow-backend/src/main/java/com/consultflow/shared/infrastructure/persistence/*.java`

### TASK-F-14: Implement Correlation ID Filter
- **Description**: Create CorrelationIdFilter with MDC integration, response header
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-07-02 to 05
- **Verification**: Integration test with header propagation
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/audit/CorrelationIdFilter.java`

### TASK-F-15: Implement Global Exception Handler
- **Description**: Create GlobalExceptionHandler with RFC 9457 ProblemDetail responses
- **Dependencies**: TASK-F-11
- **Acceptance**: AC-F-06-01 to 05
- **Verification**: Unit tests for all exception types
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/exception/*.java`

### TASK-F-16: Implement Security Configuration
- **Description**: Create SecurityConfig, JwtAuthenticationFilter, JwtTokenProvider, UserPrincipal
- **Dependencies**: TASK-F-13
- **Acceptance**: AC-F-10-01 to 05
- **Verification**: Public endpoints accessible, protected return 401
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/security/config/*.java`
  - `consultflow-backend/src/main/java/com/consultflow/shared/security/auth/*.java`

### TASK-F-17: Implement OpenAPI Configuration
- **Description**: Create OpenApiConfig with security schemes, API info
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-08-01 to 05
- **Verification**: `/v3/api-docs` returns valid OpenAPI 3.1 spec
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/configuration/OpenApiConfig.java`

### TASK-F-18: Implement Actuator & Health Configuration
- **Description**: Create ActuatorConfig with custom health indicators for DB, RustFS
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-09-01 to 05
- **Verification**: `/actuator/health/liveness`, `/readiness` return correct status
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/shared/configuration/ActuatorConfig.java`

### TASK-F-19: Implement Main Application Class
- **Description**: Create ConsultFlowApplication with component scanning
- **Dependencies**: All previous backend tasks
- **Acceptance**: AC-F-03-01 to 05
- **Verification**: `mvn spring-boot:run` starts successfully
- **Files**:
  - `consultflow-backend/src/main/java/com/consultflow/ConsultFlowApplication.java`

---

## Phase 4: Frontend Core Implementation

### TASK-F-20: Configure API Client & Interceptors
- **Description**: Create axios instance with request/response interceptors, token refresh logic
- **Dependencies**: TASK-F-03
- **Acceptance**: AC-F-03-04
- **Verification**: Unit tests for interceptors
- **Files**:
  - `consultflow-frontend/src/services/api/client.ts`
  - `consultflow-frontend/src/services/api/interceptors.ts`
  - `consultflow-frontend/src/services/api/endpoints.ts`

### TASK-F-21: Implement TanStack Query Provider & Hooks
- **Description**: Create QueryProvider, useApiQuery, useApiMutation hooks
- **Dependencies**: TASK-F-20
- **Acceptance**: AC-F-03-04
- **Verification**: Component tests for hooks
- **Files**:
  - `consultflow-frontend/src/app/providers/QueryProvider.tsx`
  - `consultflow-frontend/src/hooks/useApi.ts`

### TASK-F-22: Implement Router & Layouts
- **Description**: Create router with MainLayout, AuthLayout, route definitions
- **Dependencies**: TASK-F-03
- **Acceptance**: AC-F-01-02
- **Verification**: Navigation works in browser
- **Files**:
  - `consultflow-frontend/src/app/router.tsx`
  - `consultflow-frontend/src/app/layouts/MainLayout.tsx`
  - `consultflow-frontend/src/app/layouts/AuthLayout.tsx`

### TASK-F-23: Implement Authentication Feature (UI Only)
- **Description**: Create LoginPage, RegisterPage, LoginForm, RegisterForm with React Hook Form + Zod
- **Dependencies**: TASK-F-22
- **Acceptance**: AC-F-01-02
- **Verification**: Forms render, validation works, submission calls API
- **Files**:
  - `consultflow-frontend/src/features/authentication/**`

### TASK-F-24: Configure Tailwind & shadcn/ui
- **Description**: Set up Tailwind CSS, install shadcn/ui components (Button, Input, Card, etc.)
- **Dependencies**: TASK-F-03
- **Acceptance**: AC-F-01-02
- **Verification**: Components render with correct styling
- **Files**:
  - `consultflow-frontend/src/styles/**`
  - `consultflow-frontend/src/components/ui/**`

### TASK-F-25: Implement Theme Provider (Light/Dark)
- **Description**: Create ThemeProvider with localStorage persistence, CSS variables
- **Dependencies**: TASK-F-24
- **Acceptance**: AC-F-01-02
- **Verification**: Theme toggle works, persists across reloads
- **Files**:
  - `consultflow-frontend/src/app/providers/ThemeProvider.tsx`

---

## Phase 5: Testing & Quality Gates

### TASK-F-26: Write Backend Unit Tests
- **Description**: Test value objects, exceptions, TenantContext, CorrelationId
- **Dependencies**: TASK-F-10 to TASK-F-14
- **Acceptance**: AC-F-11-01
- **Verification**: `mvn test -DskipITs` passes
- **Files**:
  - `consultflow-backend/src/test/java/com/consultflow/shared/**/*Test.java`

### TASK-F-27: Write Backend Integration Tests
- **Description**: Test repository base, tenant isolation, security filter chain, exception handler
- **Dependencies**: TASK-F-05, TASK-F-13, TASK-F-15, TASK-F-16
- **Acceptance**: AC-F-11-02
- **Verification**: `mvn verify -DskipUTs` passes with Testcontainers
- **Files**:
  - `consultflow-backend/src/test/java/com/consultflow/shared/**/*IntegrationTest.java`

### TASK-F-28: Write ArchUnit Tests
- **Description**: Implement architecture rules for module boundaries, annotations, naming
- **Dependencies**: TASK-F-01
- **Acceptance**: AC-F-01-04, AC-F-11-03
- **Verification**: `mvn test -Dtest=*ArchitectureTest` passes
- **Files**:
  - `consultflow-backend/src/test/java/com/consultflow/shared/architecture/ArchitectureTest.java`

### TASK-F-29: Write Frontend Unit/Component Tests
- **Description**: Test API client, hooks, LoginForm, authentication flows
- **Dependencies**: TASK-F-20 to TASK-F-23
- **Acceptance**: AC-F-11-04
- **Verification**: `npm run test -- --run` passes
- **Files**:
  - `consultflow-frontend/src/**/*.test.tsx`
  - `consultflow-frontend/tests/setup.ts`

### TASK-F-30: Write Frontend E2E Tests
- **Description**: Playwright test for login page, navigation
- **Dependencies**: TASK-F-23
- **Acceptance**: AC-F-11-04
- **Verification**: `npm run test:e2e` passes
- **Files**:
  - `consultflow-frontend/tests/e2e/auth.spec.ts`

### TASK-F-31: Configure CI Pipeline
- **Description**: Create GitHub Actions workflows for backend, frontend, combined
- **Dependencies**: All implementation tasks
- **Acceptance**: AC-F-11-05, AC-F-12-01 to 05
- **Verification**: Push to GitHub triggers workflow, all jobs pass
- **Files**:
  - `.github/workflows/backend-tests.yml`
  - `.github/workflows/frontend-tests.yml`
  - `.github/workflows/ci.yml`

---

## Phase 6: Documentation & Verification

### TASK-F-32: Create README.md
- **Description**: Document project overview, quick start, architecture summary
- **Dependencies**: All implementation tasks
- **Acceptance**: NFR-F-03
- **Verification**: New developer can follow README to running environment
- **Files**:
  - `README.md`

### TASK-F-33: Create ARCHITECTURE.md
- **Description**: Document system architecture, module dependencies, data flow
- **Dependencies**: All implementation tasks
- **Acceptance**: NFR-F-03
- **Verification**: Document exists and is accurate
- **Files**:
  - `ARCHITECTURE.md`

### TASK-F-34: Verify Full Stack Integration
- **Description**: Run complete stack via Docker Compose, verify all endpoints
- **Dependencies**: TASK-F-08, TASK-F-19, TASK-F-22
- **Acceptance**: All AC-F-03, AC-F-04, AC-F-05, AC-F-09
- **Verification**: Manual verification checklist
- **Checklist**:
  - [ ] `docker-compose up -d` → all containers healthy
  - [ ] `curl http://localhost:8080/actuator/health` → UP
  - [ ] `curl http://localhost:8080/actuator/health/readiness` → UP (db, rustfs)
  - [ ] `curl http://localhost:8080/v3/api-docs` → valid JSON
  - [ ] `open http://localhost:8080/swagger-ui.html` → loads
  - [ ] `open http://localhost:5173` → loads frontend
  - [ ] `curl http://localhost:9001` → RustFS console
  - [ ] `curl http://localhost:8025` → Mailpit UI
  - [ ] Logs show JSON with correlationId
  - [ ] Request to `/api/v1/test` (create test endpoint) returns 401 without token

### TASK-F-35: Update Specification Status
- **Description**: Mark all tasks complete, update requirements traceability
- **Dependencies**: All verification tasks
- **Acceptance**: All ACs verified
- **Verification**: This task list shows all checkboxes checked

---

## Task Execution Order

```
Phase 1 (Structure & Config)
  TASK-F-01 → TASK-F-02 → TASK-F-03 → TASK-F-04

Phase 2 (Database & Infra)
  TASK-F-05 → TASK-F-06 → TASK-F-07 → TASK-F-08 → TASK-F-09

Phase 3 (Backend Core)
  TASK-F-10 → TASK-F-11 → TASK-F-12 → TASK-F-13 → TASK-F-14
  → TASK-F-15 → TASK-F-16 → TASK-F-17 → TASK-F-18 → TASK-F-19

Phase 4 (Frontend Core)
  TASK-F-20 → TASK-F-21 → TASK-F-22 → TASK-F-23 → TASK-F-24 → TASK-F-25

Phase 5 (Testing)
  TASK-F-26 → TASK-F-27 → TASK-F-28 → TASK-F-29 → TASK-F-30 → TASK-F-31

Phase 6 (Docs & Verify)
  TASK-F-32 → TASK-F-33 → TASK-F-34 → TASK-F-35
```

---

## Notes

1. **Do not skip tasks** - Each builds on the previous
2. **Run verification after each task** - Don't accumulate unverified changes
3. **Commit after each task** - Clear history for review
4. **Update task status** - Check off in this file as completed
5. **Blockers** - If a task cannot complete, document why and create follow-up task