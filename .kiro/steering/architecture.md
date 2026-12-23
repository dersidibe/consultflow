# ConsultFlow - Architecture Steering Document

## Architectural Style

**Modular Monolith** with clear domain boundaries, following:
- Domain-Driven Design (DDD)
- Clean Architecture
- Hexagonal Architecture (Ports and Adapters)
- SOLID Principles
- Separation of Concerns

## High-Level Structure

```
consultflow-backend/
  src/main/java/com/consultflow/
    ConsultFlowApplication.java

    shared/
      domain/           # Shared kernel: value objects, exceptions, events
      application/      # Shared application services, base classes
      infrastructure/   # Shared infrastructure: config, security, tenant, audit
      security/         # Spring Security configuration, JWT, RBAC
      tenant/           # TenantContext, TenantResolver, tenant-aware repositories
      exception/        # Global exception handling, RFC 9457 Problem Details
      audit/            # Audit logging infrastructure
      configuration/    # Shared Spring configuration

    identity/           # Authentication, users, roles, permissions
    organization/       # Organization/tenant management
    crm/                # Clients, contacts, opportunities
    presales/           # Pre-sales, requirements, estimates, proposals
    diagnostics/        # Diagnostics, questionnaires, gap analysis
    architecture/       # Business processes, IS mapping
    projects/           # Projects, tasks, milestones, resources
    deployment/         # Deployment plans, migration
    operatingmodel/     # TOM, AS-IS/TO-BE, impact analysis, change mgmt
    governance/         # Meetings, COPIL, minutes, actions
    risks/              # Risks, issues, mitigations
    contracts/          # Contracts, obligations, deliverables
    finance/            # Revenue, quotes, invoices, profitability
    documents/          # Document management, storage abstraction
    notifications/      # Notifications, notification preferences
    reporting/          # Dashboards, reports, aggregations

  src/main/resources/
    db/migration/       # Flyway migrations (V1__*, V2__*, etc.)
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

### Shared Kernel (consultflow-shared)
- Value Objects: `TenantId`, `UserId`, `OrganizationId`, `Money`, `Email`, `Percentage`
- Domain Events: `DomainEvent`, `EventPublisher`
- Exceptions: `BusinessRuleViolationException`, `EntityNotFoundException`, `UnauthorizedAccessException`
- Base Classes: `AggregateRoot`, `Entity`, `ValueObject`
- Annotations: `@DomainService`, `@ApplicationService`

## Domain-Driven Design Patterns

### Aggregates
- Each module defines its own aggregates
- Aggregate roots enforce invariants
- Repository per aggregate root

### Domain Services
- Stateless operations spanning multiple aggregates
- Named `*DomainService` in domain package

### Domain Events
- Published from aggregate methods
- Handled by application services in same or other modules
- Async via Spring Event Publishing

### Repositories
- Interface in domain, implementation in infrastructure
- Tenant-aware by default (tenant_id filtered automatically)
- Query methods for read models

## Cross-Module Communication

### Synchronous (within transaction)
- Application service calls shared kernel or own module domain services
- Not directly calling other modules' domain services

### Asynchronous (eventual consistency)
- Domain events published from aggregates
- Event listeners in application layer
- Use `@EventListener` or `ApplicationEventPublisher`

## Multi-Tenancy Architecture

### Strategy: Shared Database, Shared Schema, Tenant Discriminator Column
- Every tenant-owned table has `tenant_id` UUID column
- `TenantContext` holds current tenant via `ThreadLocal` / `ContextHolder`
- `TenantResolver` extracts tenant from authenticated user's membership
- Repository base class automatically applies `tenant_id` filter
- PostgreSQL Row-Level Security (RLS) as defense-in-depth

### Tenant Resolution Flow
```
Request → JwtAuthenticationFilter → TenantResolverFilter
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
- JWT Access Tokens (15-30 min expiry)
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

## API Design Principles

### REST Conventions
- Versioned: `/api/v1/`
- Plural resource names: `/clients`, `/projects`, `/tasks`
- Nested for clear ownership: `/projects/{projectId}/tasks`
- Consistent HTTP verbs and status codes

### Response Standards
- Success: 200, 201, 204 with body or empty
- Error: RFC 9457 Problem Details (application/problem+json)
- Pagination: `Pageable` + `PagedModel` (Spring Data Web)
- Filtering/Sorting: RSQL or query parameters

### DTOs
- Request DTOs: validation annotations, no business logic
- Response DTOs: flat, no circular references, no JPA entities
- Mapping: MapStruct or manual in application layer

## Database Design Principles

### Conventions
- UUID primary keys (generated by application, not DB)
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

## Error Handling

### Global Exception Handler
- `@RestControllerAdvice` in shared.exception
- Maps exceptions to RFC 9457 Problem Details
- Logs full stack trace server-side, returns sanitized response
- Correlation ID included in error response

### Exception Hierarchy
```
BusinessException (400)
  ├── BusinessRuleViolationException
  ├── EntityNotFoundException (404)
  ├── ConflictException (409)
  └── UnauthorizedAccessException (403)
```

## Testing Architecture

### Layers
1. **Unit Tests** - Domain logic, pure functions, no Spring context
2. **Integration Tests** - Spring context, Testcontainers PostgreSQL
   - Repository tests
   - Application service tests
   - Controller tests (MockMvc)
   - **Tenant isolation tests (CRITICAL)**
3. **Architecture Tests** - ArchUnit
   - Module boundary enforcement
   - Naming conventions
   - Annotation usage

### Test Data
- Builders/factories for domain objects
- `@Sql` for database setup
- No shared test data between tests

## Frontend Architecture (Reference)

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
    styles/           # Tailwind, global styles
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