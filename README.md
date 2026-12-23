# ConsultFlow

Enterprise SaaS Platform for Client Transformation, Project Delivery & Revenue Management

## Overview

ConsultFlow is a multi-tenant SaaS platform designed for consulting firms, ERP integrators, financial consulting firms, and enterprise digital transformation teams. It centralizes and automates the complete customer engagement lifecycle from initial opportunity qualification through project delivery, invoicing, and revenue optimization.

## Architecture

- **Backend**: Java 21, Spring Boot 3.2, PostgreSQL 16, Maven
- **Frontend**: React 18, TypeScript 5.3, Vite 5, Tailwind CSS, TanStack Query
- **Infrastructure**: Docker Compose, RustFS (S3-compatible), Mailpit (email testing)
- **Architecture Style**: Modular Monolith with DDD, Clean Architecture, Hexagonal Architecture

## Quick Start

### Prerequisites

- Docker & Docker Compose
- Java 21 (for local backend development)
- Node.js 20 (for local frontend development)

### Using Docker Compose (Recommended)

```bash
# Clone the repository
git clone <repository-url>
cd consultflow

# Start all services
docker-compose up -d

# Check service health
docker-compose ps
```

### Access Points

| Service | URL |
|---------|-----|
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| API Docs | http://localhost:8080/v3/api-docs |
| RustFS Console | http://localhost:9001 (rustfsadmin/rustfsadmin) |
| Mailpit UI | http://localhost:8025 |
| PostgreSQL | localhost:5432 (consultflow/consultflow) |

### Local Development

#### Backend

```bash
cd consultflow-backend
cp .env.example .env
mvn spring-boot:run -Dspring.profiles.active=dev
```

#### Frontend

```bash
cd consultflow-frontend
cp .env.example .env
npm install
npm run dev
```

## Project Structure

```
consultflow/
├── consultflow-backend/          # Spring Boot application
│   ├── src/main/java/com/consultflow/
│   │   ├── shared/               # Shared kernel (domain, security, tenant, audit)
│   │   ├── identity/             # Authentication & authorization
│   │   ├── organization/         # Organization/tenant management
│   │   ├── crm/                  # Client & CRM management
│   │   ├── presales/             # Sales & pre-sales management
│   │   ├── diagnostics/          # Diagnostics & gap analysis
│   │   ├── architecture/         # Business process & IS mapping
│   │   ├── projects/             # Project & task management
│   │   ├── deployment/           # Deployment & migration
│   │   ├── operatingmodel/       # Target Operating Model
│   │   ├── governance/           # Meetings, COPIL, actions
│   │   ├── risks/                # Risk & issue management
│   │   ├── contracts/            # Contract management
│   │   ├── finance/              # Revenue & financial management
│   │   ├── documents/            # Document management
│   │   ├── notifications/        # Notifications
│   │   └── reporting/            # Dashboards & reports
│   └── src/main/resources/db/migration/  # Flyway migrations
│
├── consultflow-frontend/         # React application
│   ├── src/
│   │   ├── app/                  # App shell, routing, providers
│   │   ├── features/             # Feature modules (auth, dashboard, clients, etc.)
│   │   ├── components/           # Shared UI components
│   │   ├── hooks/                # Shared React hooks
│   │   ├── services/api/         # API client & endpoints
│   │   ├── lib/                  # Utilities
│   │   └── styles/               # Global styles
│
├── docker-compose.yml            # Local development stack
├── .github/workflows/            # CI/CD pipelines
└── docs/                         # Documentation
```

## Key Features

### Multi-Tenancy
- Strict tenant isolation at database and application level
- Row-Level Security (RLS) policies in PostgreSQL
- Tenant context resolved from authenticated user's organization membership

### Security
- JWT access tokens (15 min) with refresh token rotation (7 days)
- HttpOnly, Secure, SameSite=Strict cookies for refresh tokens
- Role-based access control (10 roles, 60+ permissions)
- RFC 9457 Problem Details for error responses
- Security headers (CSP, HSTS, X-Frame-Options)

### Observability
- Structured JSON logging with correlation IDs
- Spring Boot Actuator health endpoints (liveness/readiness)
- Prometheus metrics exposition
- OpenTelemetry-ready tracing

## Development

### Running Tests

```bash
# Backend tests
cd consultflow-backend
mvn test                    # Unit tests
mvn verify                  # Integration tests (requires PostgreSQL)
mvn test -Dtest=*ArchitectureTest  # Architecture tests

# Frontend tests
cd consultflow-frontend
npm run test:run            # Unit tests
npm run test:e2e            # E2E tests (requires running frontend)
npm run typecheck           # TypeScript check
npm run lint                # ESLint
```

### Database Migrations

```bash
# Create new migration
touch consultflow-backend/src/main/resources/db/migration/V{next}__{description}.sql

# Run migrations (automatic on startup)
mvn flyway:migrate
```

### Code Quality

- **Backend**: SpotBugs + FindSecBugs, Checkstyle (Google style), OWASP Dependency Check
- **Frontend**: ESLint, Prettier, TypeScript strict mode
- **Architecture**: ArchUnit tests enforce module boundaries

## Configuration

### Environment Variables

Key variables (see `.env.example` for complete list):

```env
# Database
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/consultflow
SPRING_DATASOURCE_USERNAME=consultflow
SPRING_DATASOURCE_PASSWORD=consultflow

# JWT
JWT_SECRET=your-256-bit-secret-key
JWT_ACCESS_TOKEN_EXPIRY=900000
JWT_REFRESH_TOKEN_EXPIRY=604800000

# RustFS
RUSTFS_ENDPOINT=http://localhost:9000
RUSTFS_ACCESS_KEY=rustfsadmin
RUSTFS_SECRET_KEY=rustfsadmin

# Frontend
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

## Documentation

- [Architecture](ARCHITECTURE.md) - System architecture and module dependencies
- [Database](DATABASE.md) - ERD, migrations, RLS policies
- [API](API.md) - REST API contracts and error handling
- [Security](SECURITY.md) - Authentication, authorization, data protection
- [Deployment](DEPLOYMENT.md) - Production deployment guide
- [Development](DEVELOPMENT.md) - Local development guide

## License

Apache 2.0 - See [LICENSE](LICENSE) for details.

## Contributing

Please read [CONTRIBUTING.md](CONTRIBUTING.md) for details on our code of conduct and the process for submitting pull requests.