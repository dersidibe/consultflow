# ConsultFlow Architecture

## Overview

ConsultFlow follows a **Modular Monolith** architecture with clear domain boundaries, implementing:
- **Domain-Driven Design (DDD)**
- **Clean Architecture**
- **Hexagonal Architecture (Ports and Adapters)**
- **SOLID Principles**

## High-Level Structure

```
consultflow-backend/
  src/main/java/com/consultflow/
    ConsultFlowApplication.java

    shared/                    # Shared kernel
      domain/                  # Value objects, exceptions, events, base classes
      application/             # Base application services
      infrastructure/          # Config, persistence, security, tenant, audit
      security/                # Spring Security config, JWT, RBAC
      tenant/                  # TenantContext, TenantResolver
      exception/               # Global exception handling (RFC 9457)
      audit/                   # Correlation ID, audit logging
      configuration/           # OpenAPI, Actuator, Jackson, MapStruct

    identity/                  # Authentication, users, roles, permissions
    organization/              # Organization/tenant management
    crm/                       # Clients, contacts, opportunities
    presales/                  # Pre-sales, requirements, estimates, proposals
    diagnostics/               # Diagnostics, questionnaires, gap analysis
    architecture/              # Business processes, IS mapping
    projects/                  # Projects, tasks, milestones, resources
    deployment/                # Deployment plans, migration
    operatingmodel/            # TOM, AS-IS/TO-BE, impact analysis, change mgmt
    governance/                # Meetings, COPIL, minutes, actions
    risks/                     # Risks, issues, mitigations
    contracts/                 # Contracts, obligations, deliverables
    finance/                   # Revenue, quotes, invoices, profitability
    documents/                 # Document management, storage abstraction
    notifications/             # Notifications, preferences
    reporting/                 # Dashboards, reports, aggregations

  src/main/resources/
    db/migration/              # Flyway migrations (V1__*, V2__*, etc.)
    application.yml
    application-dev.yml
    application-test.yml
```

## Module Boundaries & Dependency Rules

### Allowed Dependencies
```
Presentation → Application → Domain ← Infrastructure
                    ↑
              Shared Kernel
```

### Forbidden Dependencies
- Domain must not depend on Application, Infrastructure, or Presentation
- Application must not depend on Presentation
- Modules must not directly access other modules' Domain or Infrastructure
- Cross-module communication via Domain Events or Shared Kernel only

## Shared Kernel (consultflow-shared)

### Value Objects
- `TenantId`, `UserId`, `OrganizationId`, `CorrelationId`, `Money`, `Percentage`

### Domain Events
- `DomainEvent` interface, `EventPublisher` (Spring-based)

### Exceptions
- `BusinessException` hierarchy: `BusinessRuleViolationException`, `EntityNotFoundException`, `ConflictException`, `UnauthorizedAccessException`
- `ErrorCode` enum with HTTP status mapping

### Base Classes
- `AggregateRoot<ID>` - domain events, correlation ID
- `Entity<ID>` - identity-based equality
- `ValueObject` - marker interface

### Annotations
- `@DomainService` - marks domain services
- `@ApplicationService` - marks application services (combines `@Service` + `@Transactional`)

## Multi-Tenancy Architecture

### Strategy: Shared Database, Shared Schema, Tenant Discriminator Column
- Every tenant-owned table has `tenant_id` UUID column
- `TenantContext` holds current tenant via `ThreadLocal`
- `TenantResolutionFilter` extracts tenant from authenticated user's membership
- Repository base class automatically applies `tenant_id` filter
- PostgreSQL Row-Level Security (RLS) as defense-in-depth

### Tenant Resolution Flow
```
Request → JwtAuthenticationFilter → TenantResolutionFilter
  → TenantContext.set(tenantId) → Controller → Service → Repository
  → TenantContext.clear() (finally block)
```

### Critical Rules
- NEVER trust `tenant_id` from request body or path variable
- ALWAYS resolve from authenticated principal's organization membership
- ALL queries must include tenant filter (enforced by base repository)
- Integration tests must verify cross-tenant isolation

## Security Architecture

### Authentication
- JWT Access Tokens (RS256, 15 min expiry)
- Refresh Tokens (rotation, revocation, stored hashed)
- HttpOnly Secure SameSite=Strict cookies for refresh tokens
- CSRF protection for cookie-based endpoints

### Authorization
- `@PreAuthorize` on controller methods
- Permission evaluation via `PermissionEvaluator`
- Resource-level checks in application services
- Tenant isolation enforced before authorization

### Layers
```
HTTP Request
  → SecurityFilterChain (JWT validation, authentication)
  → TenantResolverFilter (tenant context)
  → Controller (@PreAuthorize for role/permission)
  → Application Service (resource ownership, business rules)
  → Repository (tenant filter auto-applied)
```

## API Design

### REST Conventions
- Versioned: `/api/v1/`
- Plural resource names: `/clients`, `/projects`, `/tasks`
- Nested for clear ownership: `/projects/{projectId}/tasks`
- Consistent HTTP verbs and status codes

### Response Standards
- Success: 200, 201, 204 with body or empty
- Error: RFC 9457 Problem Details (`application/problem+json`)
- Pagination: `Pageable` + `PagedModel` (Spring Data Web)
- Filtering/Sorting: RSQL or query parameters

### DTOs
- Request DTOs: validation annotations, no business logic
- Response DTOs: flat, no circular references, no JPA entities
- Mapping: MapStruct or manual in application layer

## Database Design

### Conventions
- UUID primary keys (generated by application)
- `tenant_id` on all tenant-owned tables
- `created_at`, `updated_at` TIMESTAMPTZ
- `version` for optimistic locking on aggregates
- Foreign keys with explicit names
- Indexes on `tenant_id`, foreign keys, query predicates

### Migrations
- Flyway only, versioned: `V{version}__{description}.sql`
- No `underscore` in version numbers (V1, V2, V1_1)
- Baseline on empty schema
- Hibernate DDL: `validate` in production

### Data Integrity
- Check constraints for enums, ranges
- Unique constraints for business keys
- Cascade delete policies explicit
- Soft delete via `status = ARCHIVED` where appropriate

## Observability

### Logging
- Structured JSON logs (Logstash encoder)
- Correlation ID via `X-Correlation-ID` header / MDC
- Log levels: ERROR, WARN, INFO, DEBUG
- No sensitive data in logs (PII, tokens, passwords)

### Metrics
- Spring Boot Actuator + Micrometer
- JVM, HTTP, DB pool, cache metrics
- Custom business metrics (project count, revenue, etc.)

### Health
- Liveness: `/actuator/health/liveness`
- Readiness: `/actuator/health/readiness`
- DB, RustFS, Mail connectivity checks

### Tracing
- Micrometer Tracing + OpenTelemetry ready
- Correlation ID propagation
- Span names: `http.server.request`, `db.query`, etc.

## Configuration Management

### Profiles
- `dev` - Local development (Docker Compose)
- `test` - Integration tests (Testcontainers)
- `prod` - Production (externalized config)

### Secrets
- Never in code or Docker images
- Spring Cloud Config / Vault / Kubernetes Secrets
- `.env.example` for development defaults

## Frontend Architecture

### Structure
```
consultflow-frontend/
  src/
    app/              # App shell, router, providers, layouts
    features/         # Feature modules (one per backend module)
      authentication/
      dashboard/
      organizations/
      clients/
      ...
    components/       # Shared UI components
      ui/             # shadcn/ui primitives
      forms/
      tables/
      charts/
      layouts/
      feedback/
    hooks/            # Shared React hooks
    services/api/     # TanStack Query hooks, API client
    lib/              # Utilities, constants
    types/            # TypeScript types (mirror backend DTOs)
    utils/
    styles/
```

### State Management
- Server state: TanStack Query (React Query)
- Form state: React Hook Form + Zod
- Client UI state: React Context / useState
- No Redux/Zustand unless justified

### API Integration
- Centralized `apiClient` with interceptors
- Auto-attach JWT, correlation ID
- Error handling → toast notifications
- Type-safe via generated/openapi-typescript types

## Non-Functional Requirements

| Requirement | Target |
|-------------|--------|
| Multi-tenant scalability | 1000+ orgs, 10k+ users |
| API latency (p95) | < 500ms |
| Dashboard query latency | < 1s |
| Availability | 99.9% |
| RPO/RTO | < 1hr / < 4hr |
| Security | OWASP ASVS Level 2 |
| Data residency | EU/US configurable |

## Evolution Strategy

### Phase 1: MVP (Modular Monolith)
- All modules in single deployable
- Shared PostgreSQL, RustFS
- No Redis (add when needed for caching/jobs)

### Phase 2: Strategic Extraction
- Identify bounded contexts with independent scaling needs
- Extract to services via Strangler Fig
- Event-driven integration (Kafka/Redis Streams)

### Phase 3: Platform Capabilities
- AI-assisted project management
- ERP/CRM integrations
- Marketplace for templates
- Multi-region deployment