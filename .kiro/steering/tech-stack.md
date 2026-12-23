# ConsultFlow - Technology Stack Steering Document

## Backend

### Core Framework
| Component | Version | Notes |
|-----------|---------|-------|
| Java | 21 LTS | Eclipse Temurin or Amazon Corretto |
| Spring Boot | 3.2.x | Latest stable 3.2.x |
| Spring Framework | 6.1.x | Aligned with Boot 3.2 |
| Maven | 3.9.x | Wrapper included |

### Spring Modules
| Module | Purpose |
|--------|---------|
| spring-boot-starter-web | REST API, MVC |
| spring-boot-starter-security | Authentication, authorization |
| spring-boot-starter-data-jpa | JPA/Hibernate |
| spring-boot-starter-validation | Bean Validation (Hibernate Validator) |
| spring-boot-starter-actuator | Health, metrics, observability |
| spring-boot-starter-mail | Email (Mailpit dev, SMTP prod) |
| spring-boot-starter-cache | Caching abstraction |
| spring-boot-starter-quartz | Scheduling (future) |
| springdoc-openapi-starter-webmvc-ui | OpenAPI 3 / Swagger UI |
| flyway-core | Database migrations |

### Security
| Library | Version | Purpose |
|---------|---------|---------|
| spring-security-core | 6.2.x | Core security |
| spring-security-web | 6.2.x | Web security |
| spring-security-config | 6.2.x | Configuration |
| jjwt-api / jjwt-impl / jjwt-jackson | 0.12.x | JWT token handling |
| bcrypt / argon2 | via Spring Security | Password hashing |

### Database
| Component | Version | Notes |
|-----------|---------|-------|
| PostgreSQL | 16.x | Primary database |
| HikariCP | 5.0.x | Connection pool (Spring Boot default) |
| Hibernate | 6.4.x | JPA provider (Spring Boot managed) |
| Flyway | 10.x | Migrations |

### Testing
| Library | Version | Purpose |
|---------|---------|---------|
| JUnit Jupiter | 5.10.x | Unit testing |
| Mockito | 5.x | Mocking |
| AssertJ | 3.24.x | Fluent assertions |
| Spring Boot Test | 3.2.x | Integration testing |
| Testcontainers | 1.19.x | PostgreSQL, RustFS, Mailpit containers |
| Testcontainers Spring Boot | 1.19.x | Auto-configuration |
| ArchUnit | 1.2.x | Architecture tests |
| WireMock | 3.5.x | HTTP mocking (external APIs) |

### Utilities
| Library | Version | Purpose |
|---------|---------|---------|
| MapStruct | 1.5.x | DTO mapping (annotation processor) |
| Lombok | 1.18.x | Boilerplate reduction |
| Jackson | 2.16.x | JSON (Spring Boot managed) |
| Apache Commons Lang3 | 3.14.x | Utilities |
| Google Guava | 32.x | Collections, caching |
| Resilience4j | 2.2.x | Circuit breaker, retry (future) |

### Observability
| Library | Version | Purpose |
|---------|---------|---------|
| micrometer-registry-prometheus | 1.12.x | Prometheus metrics |
| logstash-logback-encoder | 7.4.x | JSON structured logging |
| opentelemetry-api / sdk | 1.36.x | Tracing (future) |

## Frontend

### Core
| Component | Version | Notes |
|-----------|---------|-------|
| React | 18.2.x | Latest stable |
| TypeScript | 5.3.x | Strict mode |
| Vite | 5.x | Build tool, dev server |
| React Router | 6.21.x | Routing |

### State & Data
| Library | Version | Purpose |
|---------|---------|---------|
| @tanstack/react-query | 5.x | Server state, caching |
| @tanstack/react-query-devtools | 5.x | DevTools |
| react-hook-form | 7.49.x | Form state |
| @hookform/resolvers | 3.3.x | Zod resolver |
| zod | 3.22.x | Schema validation |

### UI Framework
| Library | Version | Purpose |
|---------|---------|---------|
| Tailwind CSS | 3.4.x | Utility-first CSS |
| shadcn/ui | Latest | Component primitives (Radix UI) |
| class-variance-authority | 0.7.x | Variant styling |
| clsx / tailwind-merge | 2.x / 2.x | Class composition |
| lucide-react | 0.303.x | Icons |
| recharts | 2.10.x | Charts |
| @dnd-kit/core | 6.1.x | Drag & drop (Kanban) |

### Gantt/Timeline Component Options (Evaluate)
| Library | Notes |
|---------|-------|
| frappe-gantt | Lightweight, MIT |
| @bryntum/gantt | Commercial, feature-rich |
| react-gantt-chart | Simple, open source |
| Custom (recharts + dnd-kit) | Full control, more work |

**Decision:** Start with `frappe-gantt` or custom Recharts-based for MVP, evaluate Bryntum for advanced needs.

### Development Tools
| Tool | Version | Purpose |
|------|---------|---------|
| ESLint | 8.56.x | Linting |
| @typescript-eslint | 6.19.x | TypeScript linting |
| Prettier | 3.2.x | Formatting |
| Vitest | 1.2.x | Unit testing |
| @testing-library/react | 14.1.x | Component testing |
| Playwright | 1.41.x | E2E testing |
| @vitejs/plugin-react | 4.2.x | Vite React plugin |

### Type Generation
| Tool | Purpose |
|------|---------|
| openapi-typescript | Generate TS types from OpenAPI spec |
| orms | ORM-like types (future) |

## Infrastructure & DevOps

### Containerization
| Tool | Version | Purpose |
|------|---------|---------|
| Docker | 24.x+ | Container runtime |
| Docker Compose | 2.24.x | Local orchestration |
| Multi-stage Dockerfiles | - | Build optimization |

### Local Development Stack (docker-compose.yml)
| Service | Image | Purpose |
|---------|-------|---------|
| postgres | postgres:16-alpine | Database |
| rustfs | rustfs/rustfs:latest | S3-compatible object storage |
| mailpit | axllent/mailpit:latest | Email testing UI + SMTP |
| backend | consultflow-backend:dev | Spring Boot app |
| frontend | consultflow-frontend:dev | Vite dev server / Nginx |

### CI/CD
| Platform | Purpose |
|----------|---------|
| GitHub Actions | CI pipelines |
| Maven | Build, test, package backend |
| npm/Vite | Build, test, lint frontend |
| Docker | Build images |
| Trivy | Container vulnerability scanning |
| SonarCloud | Code quality (optional) |

### Production Target (Reference)
| Component | Option |
|-----------|--------|
| Kubernetes | EKS/GKE/AKS |
| PostgreSQL | RDS/Cloud SQL/Managed |
| Object Storage | S3/GCS/Azure Blob |
| Redis | ElastiCache/Memorystore (when needed) |
| Secrets | Vault/Secrets Manager |
| TLS | cert-manager + Let's Encrypt |
| Ingress | NGINX/Traefik |
| Monitoring | Prometheus + Grafana |
| Logging | Loki / ELK / Cloud Logging |
| Tracing | Tempo / Jaeger / Cloud Trace |

## Version Pinning Policy

### Rules
1. **All versions pinned** in `pom.xml` (properties) and `package.json`
2. **No SNAPSHOT** dependencies in production builds
3. **No version ranges** in dependencies
4. **Dependency updates** via Dependabot/Renovate with PR review
5. **Spring Boot BOM** manages Spring ecosystem versions
6. **Plugin versions** pinned in `pluginManagement`

### Backend (pom.xml properties)
```xml
<properties>
    <java.version>21</java.version>
    <spring-boot.version>3.2.3</spring-boot.version>
    <mapstruct.version>1.5.5.Final</mapstruct.version>
    <lombok.version>1.18.30</lombok.version>
    <testcontainers.version>1.19.3</testcontainers.version>
    <archunit.version>1.2.1</archunit.version>
    <jjwt.version>0.12.5</jjwt.version>
</properties>
```

### Frontend (package.json)
```json
{
  "dependencies": {
    "react": "^18.2.0",
    "typescript": "^5.3.3",
    "@tanstack/react-query": "^5.17.0",
    "react-hook-form": "^7.49.3",
    "zod": "^3.22.4",
    "tailwindcss": "^3.4.1",
    "lucide-react": "^0.303.0",
    "recharts": "^2.10.3"
  },
  "devDependencies": {
    "vite": "^5.0.10",
    "vitest": "^1.2.0",
    "playwright": "^1.41.0",
    "eslint": "^8.56.0",
    "prettier": "^3.2.4"
  }
}
```

## Dependency Management Rules

### Backend
- Use Spring Boot BOM: `<parent>` or `<dependencyManagement>`
- Declare versions in `<properties>`, reference as `${version}`
- MapStruct: annotation processor path configured
- Lombok: `annotationProcessor` + `compileOnly`
- Testcontainers: BOM for version alignment

### Frontend
- Exact versions in `package.json` (no `^` or `~` for major deps)
- `package-lock.json` committed
- `npm ci` in CI
- Peer dependencies resolved explicitly

## Build & Quality Gates

### Backend (Maven)
```bash
# CI Pipeline
mvn verify                    # compile, test, integration-test, check
mvn spotbugs:check            # Static analysis
mvn checkstyle:check          # Code style
mvn dependency-check:check    # OWASP dependency check
```

### Frontend (npm)
```bash
# CI Pipeline
npm ci                        # Clean install
npm run typecheck             # tsc --noEmit
npm run lint                  # eslint
npm run test                  # vitest
npm run test:e2e              # playwright
npm run build                 # production build
```

## Environment-Specific Configuration

### Development (.env.example)
```env
# Database
POSTGRES_DB=consultflow
POSTGRES_USER=consultflow
POSTGRES_PASSWORD=changeme
POSTGRES_HOST=localhost
POSTGRES_PORT=5432

# RustFS
RUSTFS_ROOT_USER=rustfsadmin
RUSTFS_ROOT_PASSWORD=rustfsadmin
RUSTFS_ENDPOINT=http://localhost:9000

# Mailpit
MAILPIT_HOST=localhost
MAILPIT_PORT=1025
MAILPIT_HTTP_PORT=8025

# Backend
SPRING_PROFILES_ACTIVE=dev
JWT_SECRET=dev-secret-change-in-production-min-256-bits
JWT_ACCESS_TOKEN_EXPIRY=900000
JWT_REFRESH_TOKEN_EXPIRY=604800000

# Frontend
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

### Production (Template - Never Commit Real Values)
```env
# Database (Managed Service)
SPRING_DATASOURCE_URL=jdbc:postgresql://${DB_HOST}:5432/${DB_NAME}
SPRING_DATASOURCE_USERNAME=${DB_USER}
SPRING_DATASOURCE_PASSWORD=${DB_PASSWORD}

# RustFS / S3
RUSTFS_ENDPOINT=https://${S3_ENDPOINT}
RUSTFS_ACCESS_KEY=${S3_ACCESS_KEY}
RUSTFS_SECRET_KEY=${S3_SECRET_KEY}
RUSTFS_BUCKET=${S3_BUCKET}

# Email (SMTP)
SPRING_MAIL_HOST=${SMTP_HOST}
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=${SMTP_USER}
SPRING_MAIL_PASSWORD=${SMTP_PASSWORD}

# Security
JWT_SECRET=${JWT_SECRET_256_BITS}
JWT_ACCESS_TOKEN_EXPIRY=900000
JWT_REFRESH_TOKEN_EXPIRY=604800000

# Observability
OTEL_EXPORTER_OTLP_ENDPOINT=${OTEL_ENDPOINT}
```

## Upgrade Strategy

### Schedule
- **Patch versions**: Monthly (security fixes)
- **Minor versions**: Quarterly (features, improvements)
- **Major versions**: Planned migration (Java 21→25, Spring Boot 3→4, React 18→19)

### Process
1. Dependabot/Renovate creates PR
2. CI runs full test suite
3. Review changelog for breaking changes
4. Update steering docs if conventions change
5. Merge after approval

## Prohibited Technologies

| Category | Prohibited | Reason |
|----------|------------|--------|
| Database | MySQL, MongoDB, H2 (prod) | PostgreSQL only |
| ORM | JDBI, jOOQ (for now) | Hibernate/JPA standard |
| Frontend State | Redux, MobX, Zustand | TanStack Query sufficient |
| CSS | CSS Modules, Styled Components | Tailwind + shadcn/ui |
| Build | Webpack, Create React App | Vite |
| Auth | OAuth2/OIDC provider (build) | Use Keycloak/Auth0 if needed |
| Messaging | RabbitMQ, Kafka (MVP) | Add when async needed |
| Caching | Redis (MVP) | Add when needed |