# ConsultFlow - Development Workflow Steering Document

## Development Methodology

**Specification-Driven Development** using Kiro workflow:
1. **Steering Files** - Define permanent project conventions
2. **Specifications** - Requirements, Design, Tasks for each feature
3. **Implementation** - Incremental, verified against spec
4. **Validation** - Tests, quality gates, documentation updates

---

## Git Workflow

### Branch Strategy
```
main (protected)
  ├── release/v1.0.0 (release branches)
  ├── hotfix/description (from main)
  └── feature/JIRA-123-short-description (feature branches)
```

### Branch Rules
- **main**: Protected, requires PR, status checks must pass
- **feature/***: Short-lived (< 2 weeks), rebased on main regularly
- **release/***: Created from main for production releases
- **hotfix/***: From main, merged back to main and develop

### Commit Convention (Conventional Commits)
```
<type>(<scope>): <subject>

<body>

<footer>
```

| Type | Description |
|------|-------------|
| feat | New feature |
| fix | Bug fix |
| refactor | Code restructuring |
| test | Adding/modifying tests |
| docs | Documentation changes |
| chore | Maintenance, deps, build |
| perf | Performance improvement |
| security | Security fix |
| ci | CI/CD changes |

**Examples:**
```
feat(projects): add weighted progress calculation
fix(auth): prevent refresh token reuse after rotation
refactor(finance): extract profitability calculator service
test(risks): add tenant isolation integration tests
docs(api): update OpenAPI spec for invoice endpoints
chore(deps): upgrade Spring Boot to 3.2.3
```

### Pull Request Process
1. **Create PR** from feature branch to main
2. **Description** must include:
   - Link to specification/task
   - Summary of changes
   - Testing done
   - Screenshots (UI changes)
3. **Required Checks** (all must pass):
   - Backend: compile, unit tests, integration tests, ArchUnit, spotbugs, checkstyle
   - Frontend: typecheck, lint, unit tests, build
   - Security: dependency check, container scan
4. **Review**: Minimum 1 approval, no unresolved comments
5. **Merge**: Squash and merge, delete branch

---

## Specification-Driven Implementation

### Specification Structure
```
.kiro/specs/
  01-foundation/
    requirements.md
    design.md
    tasks.md
  02-identity-and-multi-tenancy/
    requirements.md
    design.md
    tasks.md
  ...
```

### Requirements Format (EARS Notation)
```
REQ-<spec>-<number>: The system shall <action> when <condition>.

AC-<spec>-<number>: Given <context>, when <action>, then <outcome>.
```

**Example:**
```
REQ-02-01: The system shall authenticate users with email and password.

AC-02-01: Given a registered user with verified email, when they provide correct credentials, then they receive a valid access token and refresh token cookie.
AC-02-02: Given a registered user, when they provide incorrect password, then authentication fails with 401 and account lockout increments.
```

### Design Document Sections
1. **Domain Model** - Entities, Value Objects, Aggregates, Events
2. **API Contracts** - Endpoints, Request/Response DTOs, Error codes
3. **Database Changes** - Flyway migration, indexes, constraints
4. **Security Rules** - Permissions, tenant isolation, validation
5. **Frontend Pages** - Routes, components, state management
6. **Error Handling** - Business exceptions, HTTP mapping
7. **Testing Strategy** - Unit, integration, E2E test cases

### Task Format
```markdown
- [ ] **TASK-<spec>-<number>**: <Description>
  - **Dependencies**: TASK-<spec>-<prev>
  - **Acceptance**: <Reference to AC>
  - **Verification**: <How to verify>
  - **Files**: <Expected files to create/modify>
```

---

## Feature Implementation Sequence

For every feature, follow this exact order:

### Phase 1: Design & Database
1. Read steering files + specification
2. Design domain model (entities, VOs, events)
3. Design database changes (Flyway migration)
4. **Create Flyway migration** - Run locally, verify
5. Update specification task status

### Phase 2: Backend Domain & Application
6. Implement domain entities, value objects, events
7. Implement repository interfaces (domain)
8. Implement domain services (business logic)
9. Implement application services (use cases)
9. Write unit tests for domain logic
10. Write integration tests for repositories/services
11. Run tests, verify coverage

### Phase 3: Backend Infrastructure & Presentation
12. Implement JPA entities & repository implementations
13. Implement REST controllers + DTOs
14. Add OpenAPI annotations
15. Add security annotations (`@PreAuthorize`)
16. Add validation annotations
17. Write controller integration tests
18. Run full test suite

### Phase 4: Frontend
19. Generate/update TypeScript types from OpenAPI
20. Implement API client hooks (TanStack Query)
21. Implement form components (React Hook Form + Zod)
22. Implement feature components/pages
23. Add routing, navigation, role-based access
24. Write component tests
25. Write E2E tests for critical paths

### Phase 5: Validation & Documentation
26. Run all quality checks (lint, typecheck, tests)
27. Verify tenant isolation with integration tests
28. Update specification task status to complete
29. Update API documentation (OpenAPI)
30. Update feature documentation (README)
31. Create ADR if architectural decision made

---

## Quality Gates (Must Pass Before Merge)

### Backend
```bash
# Compile
mvn compile

# Unit tests
mvn test -DskipITs

# Integration tests
mvn verify -DskipUTs

# Architecture tests
mvn test -Dtest=*ArchitectureTest

# Static analysis
mvn spotbugs:check checkstyle:check

# Dependency vulnerability check
mvn dependency-check:check

# Coverage (enforced minimums)
mvn jacoco:check
```

### Frontend
```bash
# Type checking
npm run typecheck

# Linting
npm run lint

# Unit tests
npm run test -- --run

# Build (verifies no TypeScript errors)
npm run build

# E2E tests (critical paths)
npm run test:e2e
```

### Combined (CI Pipeline)
```bash
# Full verification script
./scripts/verify-all.sh
```

---

## Local Development Setup

### Prerequisites
- Java 21 (Temurin/Corretto)
- Maven 3.9+
- Node.js 20 LTS
- Docker & Docker Compose
- Git

### Quick Start
```bash
# Clone
git clone <repo>
cd consultflow

# Start infrastructure
docker-compose -f docker-compose.yml up -d postgres rustfs mailpit

# Backend
cd consultflow-backend
cp .env.example .env
mvn spring-boot:run -Dspring.profiles.active=dev

# Frontend (new terminal)
cd consultflow-frontend
cp .env.example .env
npm install
npm run dev
```

### Access Points
| Service | URL |
|---------|-----|
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Actuator Health | http://localhost:8080/actuator/health |
| RustFS Console | http://localhost:9001 |
| Mailpit UI | http://localhost:8025 |
| PostgreSQL | localhost:5432 |

### Development Profiles
- **Backend**: `dev` (H2 disabled, PostgreSQL, debug logging)
- **Frontend**: `dev` (Vite dev server, proxy to backend)
- **Test**: `test` (Testcontainers, random ports)

---

## Database Migrations

### Creating Migrations
```bash
# Create new migration file
touch consultflow-backend/src/main/resources/db/migration/V{next}__{description}.sql

# Edit with SQL
# Run application to apply (dev profile auto-applies)
```

### Migration Checklist
- [ ] Version number sequential (no gaps)
- [ ] Descriptive name (snake_case)
- [ ] `IF NOT EXISTS` for tables/indexes
- [ ] Tenant_id on all tenant tables
- [ ] Audit columns (created_at, updated_at, version)
- [ ] Check constraints for enums
- [ ] Foreign keys with explicit names
- [ ] Indexes on tenant_id, FKs, query predicates
- [ ] RLS policy defined
- [ ] Tested on production-like data volume
- [ ] No data loss (backward compatible)

### Rollback Strategy
- **Forward-only** for schema changes
- **Data migrations** - separate migration, tested carefully
- **Destructive changes** (drop column/table) - never in same release
  1. Release N: Mark deprecated, stop using
  2. Release N+1: Remove after verification

---

## Code Generation

### OpenAPI → TypeScript Types
```bash
# Backend: Generate OpenAPI spec
mvn spring-boot:run -Dspringdoc.api-docs.enabled=true
curl http://localhost:8080/v3/api-docs > openapi.json

# Frontend: Generate types
npx openapi-typescript openapi.json -o src/types/api.generated.ts
```

### MapStruct Mappers
```java
@Mapper(componentModel = "spring", uses = {MoneyMapper.class})
public interface ProjectMapper {
    ProjectDto toDto(Project project);
    ProjectEntity toEntity(Project project);
    Project toDomain(ProjectEntity entity);
    
    @Mapping(target = "budget", source = "budget")
    ProjectDto toDto(ProjectEntity entity);
}
```

---

## Debugging & Troubleshooting

### Common Issues

| Issue | Solution |
|-------|----------|
| Port 8080 in use | `lsof -i :8080` → kill, or change `server.port` |
| DB connection refused | Check Docker: `docker-compose ps`, `docker-compose logs postgres` |
| Flyway migration failed | Check migration SQL, repair: `mvn flyway:repair` |
| Testcontainers not starting | Docker daemon running? `docker info` |
| Frontend API 404 | Check Vite proxy config, backend running on 8080? |
| CORS errors | Check `SecurityConfig` CORS configuration |
| Tenant context null | Check `TenantResolutionFilter` order, authentication |

### Debug Commands
```bash
# Backend logs
tail -f logs/application.log

# Database queries
docker exec -it consultflow-postgres psql -U consultflow -d consultflow

# View Flyway history
docker exec -it consultflow-postgres psql -U consultflow -d consultflow -c "SELECT * FROM flyway_schema_history;"

# RustFS files
mc ls consultflow/

# Check JVM
jcmd <pid> VM.flags
jcmd <pid> GC.heap_info
```

---

## Release Process

### Versioning
**Semantic Versioning**: MAJOR.MINOR.PATCH
- MAJOR: Breaking API changes
- MINOR: New features, backward compatible
- PATCH: Bug fixes, backward compatible

### Release Steps
1. Create `release/vX.Y.Z` branch from main
2. Update version in `pom.xml` and `package.json`
3. Update CHANGELOG.md
4. Run full test suite
5. Build Docker images
6. Security scan images
7. Deploy to staging
8. Smoke tests on staging
9. Create GitHub Release with notes
10. Merge release branch to main
11. Tag main: `git tag vX.Y.Z`
12. Deploy to production

### Hotfix Process
1. Create `hotfix/description` from main
2. Fix, test, version bump (PATCH)
3. PR to main
4. Deploy
5. Backport to current release branch if needed

---

## Documentation Maintenance

### Required Updates Per Feature
- [ ] API docs (OpenAPI annotations) - auto-generated
- [ ] Feature README in `docs/features/<feature>.md`
- [ ] Architecture Decision Record (if applicable) in `docs/adr/`
- [ ] Database docs (ERD update) in `docs/database/`
- [ ] User guide update (if user-facing)

### Documentation Structure
```
docs/
  architecture/
    system-overview.md
    module-dependencies.md
    security-model.md
  database/
    erd.mmd
    migrations.md
    rls-policies.md
  api/
    authentication.md
    error-handling.md
    versioning.md
  features/
    projects.md
    finance.md
    ...
  adr/
    001-modular-monolith.md
    002-jwt-authentication.md
    ...
  deployment/
    docker.md
    kubernetes.md
    environment-variables.md
  development/
    local-setup.md
    coding-standards.md
    testing-guide.md
```

---

## Onboarding Checklist

For new team members:
- [ ] Read all steering files (`.kiro/steering/`)
- [ ] Read architecture documentation
- [ ] Set up local development environment
- [ ] Run full test suite locally
- [ ] Complete first issue (good first issue labeled)
- [ ] Code review with mentor
- [ ] Deploy to staging independently

---

## Communication & Collaboration

### Daily Standups
- Async via Slack/Teams (written update)
- Focus: Completed, In Progress, Blockers

### Specification Reviews
- Before implementation starts
- Architect + Product Owner + Lead Dev
- Record decisions in specification

### Architecture Reviews
- For cross-module changes
- New infrastructure components
- Security-related changes

### Retrospectives
- End of each major phase
- Focus: Process, Tools, Communication
- Action items tracked in project board