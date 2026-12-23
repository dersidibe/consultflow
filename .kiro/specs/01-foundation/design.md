# Foundation Specification - Design

## 1. Backend Architecture

### 1.1 Module Structure
```
consultflow-backend/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/com/consultflow/
│   │   │   ├── ConsultFlowApplication.java
│   │   │   ├── shared/
│   │   │   │   ├── domain/
│   │   │   │   │   ├── valueobject/
│   │   │   │   │   │   ├── TenantId.java
│   │   │   │   │   │   ├── UserId.java
│   │   │   │   │   │   ├── OrganizationId.java
│   │   │   │   │   │   ├── CorrelationId.java
│   │   │   │   │   │   └── package-info.java
│   │   │   │   │   ├── exception/
│   │   │   │   │   │   ├── BusinessException.java
│   │   │   │   │   │   ├── BusinessRuleViolationException.java
│   │   │   │   │   │   ├── EntityNotFoundException.java
│   │   │   │   │   │   ├── ConflictException.java
│   │   │   │   │   │   ├── UnauthorizedAccessException.java
│   │   │   │   │   │   └── ErrorCode.java
│   │   │   │   │   ├── event/
│   │   │   │   │   │   ├── DomainEvent.java
│   │   │   │   │   │   ├── EventPublisher.java
│   │   │   │   │   │   └── package-info.java
│   │   │   │   │   ├── base/
│   │   │   │   │   │   ├── AggregateRoot.java
│   │   │   │   │   │   ├── Entity.java
│   │   │   │   │   │   ├── ValueObject.java
│   │   │   │   │   │   └── package-info.java
│   │   │   │   │   └── annotation/
│   │   │   │   │       ├── DomainService.java
│   │   │   │   │       ├── ApplicationService.java
│   │   │   │   │       └── package-info.java
│   │   │   │   ├── application/
│   │   │   │   │   ├── service/
│   │   │   │   │   │   └── BaseApplicationService.java
│   │   │   │   │   └── package-info.java
│   │   │   │   ├── infrastructure/
│   │   │   │   │   ├── configuration/
│   │   │   │   │   │   ├── JacksonConfig.java
│   │   │   │   │   │   ├── MapStructConfig.java
│   │   │   │   │   │   └── package-info.java
│   │   │   │   │   ├── persistence/
│   │   │   │   │   │   ├── TenantAwareRepository.java
│   │   │   │   │   │   ├── BaseJpaRepository.java
│   │   │   │   │   │   └── package-info.java
│   │   │   │   │   └── package-info.java
│   │   │   │   ├── security/
│   │   │   │   │   ├── config/
│   │   │   │   │   │   ├── SecurityConfig.java
│   │   │   │   │   │   ├── JwtAuthenticationFilter.java
│   │   │   │   │   │   ├── JwtTokenProvider.java
│   │   │   │   │   │   └── package-info.java
│   │   │   │   │   ├── auth/
│   │   │   │   │   │   ├── UserPrincipal.java
│   │   │   │   │   │   └── package-info.java
│   │   │   │   │   └── package-info.java
│   │   │   │   ├── tenant/
│   │   │   │   │   ├── TenantContext.java
│   │   │   │   │   ├── TenantResolver.java
│   │   │   │   │   ├── TenantResolutionFilter.java
│   │   │   │   │   └── package-info.java
│   │   │   │   ├── exception/
│   │   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   │   ├── ProblemDetailBuilder.java
│   │   │   │   │   └── package-info.java
│   │   │   │   ├── audit/
│   │   │   │   │   ├── CorrelationIdFilter.java
│   │   │   │   │   ├── AuditAspect.java
│   │   │   │   │   └── package-info.java
│   │   │   │   └── configuration/
│   │   │   │       ├── OpenApiConfig.java
│   │   │   │       ├── ActuatorConfig.java
│   │   │   │       └── package-info.java
│   │   │   └── package-info.java
│   │   └── resources/
│   │       ├── db/migration/
│   │       │   └── V1__initial_schema.sql
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-test.yml
│   │       ├── logback-spring.xml
│   │       └── META-INF/
│   │           └── spring/
│   │               └── org.springframework.boot.autoconfigure.AutoConfiguration.imports
│   └── test/
│       ├── java/com/consultflow/
│       │   ├── shared/
│       │   │   ├── domain/
│       │   │   │   └── valueobject/
│       │   │   │       └── CorrelationIdTest.java
│       │   │   ├── exception/
│       │   │   │   └── GlobalExceptionHandlerTest.java
│       │   │   ├── tenant/
│       │   │   │   └── TenantContextTest.java
│       │   │   └── architecture/
│       │   │       └── ArchitectureTest.java
│       │   └── ConsultFlowApplicationTest.java
│       └── resources/
│           ├── application-test.yml
│           └── logback-test.xml
```

### 1.2 Key Classes

#### ConsultFlowApplication.java
```java
@SpringBootApplication
@EnableConfigurationProperties
public class ConsultFlowApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConsultFlowApplication.class, args);
    }
}
```

#### shared.domain.valueobject.TenantId
```java
public record TenantId(UUID value) {
    public static TenantId of(UUID value) {
        return new TenantId(Objects.requireNonNull(value));
    }
    
    public static TenantId generate() {
        return new TenantId(UUID.randomUUID());
    }
    
    @Override
    public String toString() {
        return value.toString();
    }
}
```

#### shared.domain.exception.BusinessException
```java
public abstract class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final HttpStatus status;
    
    protected BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.status = errorCode.getDefaultStatus();
    }
    
    public ErrorCode getErrorCode() { return errorCode; }
    public HttpStatus getStatus() { return status; }
}
```

#### shared.infrastructure.persistence.TenantAwareRepository
```java
@NoRepositoryBean
public interface TenantAwareRepository<T, ID> extends JpaRepository<T, ID> {
    @Query("SELECT e FROM #{#entityName} e WHERE e.tenantId = :tenantId")
    List<T> findAllByTenantId(@Param("tenantId") TenantId tenantId, Pageable pageable);
    
    @Query("SELECT e FROM #{#entityName} e WHERE e.id = :id AND e.tenantId = :tenantId")
    Optional<T> findByIdAndTenantId(@Param("id") ID id, @Param("tenantId") TenantId tenantId);
    
    @Query("SELECT COUNT(e) FROM #{#entityName} e WHERE e.tenantId = :tenantId")
    long countByTenantId(@Param("tenantId") TenantId tenantId);
}
```

#### tenant.TenantContext
```java
public final class TenantContext {
    private static final ThreadLocal<TenantId> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> PLATFORM_ADMIN = new ThreadLocal<>();
    
    public static void setTenantId(TenantId tenantId) {
        TENANT_ID.set(Objects.requireNonNull(tenantId));
    }
    
    public static TenantId getTenantId() {
        TenantId id = TENANT_ID.get();
        if (id == null) {
            throw new IllegalStateException("Tenant context not initialized. Ensure TenantResolutionFilter runs before accessing TenantContext.");
        }
        return id;
    }
    
    public static void setPlatformAdmin(boolean isPlatformAdmin) {
        PLATFORM_ADMIN.set(isPlatformAdmin);
    }
    
    public static boolean isPlatformAdmin() {
        return Boolean.TRUE.equals(PLATFORM_ADMIN.get());
    }
    
    public static void clear() {
        TENANT_ID.remove();
        PLATFORM_ADMIN.remove();
    }
}
```

#### tenant.TenantResolutionFilter
```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TenantResolutionFilter implements Filter {
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) 
            throws IOException, ServletException {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof UserPrincipal principal) {
                TenantContext.setTenantId(principal.tenantId());
                TenantContext.setPlatformAdmin(principal.isPlatformAdmin());
                
                // Set for RLS
                var jdbcTemplate = new JdbcTemplate(dataSource);
                jdbcTemplate.execute("SET LOCAL app.current_tenant = '" + principal.tenantId().value() + "'");
            }
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
```

#### exception.GlobalExceptionHandler
```java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusinessException(BusinessException ex, WebRequest request) {
        var problem = ProblemDetail.forStatus(ex.getStatus());
        problem.setTitle(ex.getErrorCode().getTitle());
        problem.setDetail(ex.getMessage());
        problem.setInstance(URI.create(request.getDescription(false).replace("uri=", "")));
        problem.setProperty("errorCode", ex.getErrorCode().name());
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());
        log.warn("Business exception: {} - {}", ex.getErrorCode(), ex.getMessage());
        return ResponseEntity.status(ex.getStatus()).body(problem);
    }
    
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(EntityNotFoundException ex, WebRequest request) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Resource Not Found");
        problem.setDetail(ex.getMessage());
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex, WebRequest request) {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Validation Failed");
        problem.setDetail("One or more fields are invalid");
        var errors = ex.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.groupingBy(
                FieldError::getField,
                Collectors.mapping(FieldError::getDefaultMessage, Collectors.toList())
            ));
        problem.setProperty("errors", errors);
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());
        return ResponseEntity.badRequest().body(problem);
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, WebRequest request) {
        log.error("Unexpected error", ex);
        var problem = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        problem.setTitle("Internal Server Error");
        problem.setDetail("An unexpected error occurred");
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
    }
}
```

#### audit.CorrelationIdFilter
```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class CorrelationIdFilter implements Filter {
    public static final String HEADER_NAME = "X-Correlation-ID";
    private static final ThreadLocal<String> CORRELATION_ID = new ThreadLocal<>();
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) 
            throws IOException, ServletException {
        var httpRequest = (HttpServletRequest) request;
        var httpResponse = (HttpServletResponse) response;
        
        var correlationId = httpRequest.getHeader(HEADER_NAME);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }
        
        CORRELATION_ID.set(correlationId);
        MDC.put("correlationId", correlationId);
        httpResponse.setHeader(HEADER_NAME, correlationId);
        
        try {
            chain.doFilter(request, response);
        } finally {
            CORRELATION_ID.remove();
            MDC.remove("correlationId");
        }
    }
    
    public static String getCorrelationId() {
        return CORRELATION_ID.get();
    }
}
```

#### security.config.SecurityConfig
```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true, securedEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {
    
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final TenantResolutionFilter tenantResolutionFilter;
    private final CorrelationIdFilter correlationIdFilter;
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/api/v1/auth/**",
                    "/actuator/health/**",
                    "/actuator/info",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html"
                ).permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(correlationIdFilter, SecurityContextHolderFilter.class)
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(tenantResolutionFilter, JwtAuthenticationFilter.class)
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; " +
                    "img-src 'self' data: https:; font-src 'self'; connect-src 'self'; " +
                    "frame-ancestors 'none'; base-uri 'self'; form-action 'self'"
                ))
                .frameOptions(FrameOptionsConfig::DENY)
                .contentTypeOptions(ContentTypeOptionsConfig::disable)
                .httpStrictTransportSecurity(hsts -> hsts
                    .maxAgeInSeconds(31536000)
                    .includeSubdomains(true)
                )
                .referrerPolicy(ReferrerPolicyConfig::strictOriginWhenCrossOrigin)
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> {
                    res.setStatus(HttpStatus.UNAUTHORIZED.value());
                    res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                })
                .accessDeniedHandler((req, res, e) -> {
                    res.setStatus(HttpStatus.FORBIDDEN.value());
                    res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                })
            );
        return http.build();
    }
    
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:3000"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("X-Correlation-ID"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
```

---

## 2. Frontend Architecture

### 2.1 Project Structure
```
consultflow-frontend/
├── package.json
├── tsconfig.json
├── tsconfig.node.json
├── vite.config.ts
├── tailwind.config.ts
├── postcss.config.js
├── eslint.config.js
├── .prettierrc
├── index.html
├── public/
│   └── vite.svg
├── src/
│   ├── main.tsx
│   ├── App.tsx
│   ├── app/
│   │   ├── router.tsx
│   │   ├── providers/
│   │   │   ├── QueryProvider.tsx
│   │   │   ├── AuthProvider.tsx
│   │   │   └── ThemeProvider.tsx
│   │   └── layouts/
│   │       ├── MainLayout.tsx
│   │       └── AuthLayout.tsx
│   ├── features/
│   │   └── authentication/
│   │       ├── api/
│   │       │   ├── authApi.ts
│   │       │   └── types.ts
│   │       ├── components/
│   │       │   ├── LoginForm.tsx
│   │       │   └── RegisterForm.tsx
│   │       ├── hooks/
│   │       │   ├── useAuth.ts
│   │       │   └── useLogin.ts
│   │       ├── pages/
│   │       │   ├── LoginPage.tsx
│   │       │   └── RegisterPage.tsx
│   │       └── index.ts
│   ├── components/
│   │   ├── ui/           # shadcn/ui components
│   │   ├── forms/
│   │   ├── layouts/
│   │   └── feedback/
│   ├── hooks/
│   │   ├── useApi.ts
│   │   └── useDebounce.ts
│   ├── services/
│   │   └── api/
│   │       ├── client.ts
│   │       ├── interceptors.ts
│   │       └── endpoints.ts
│   ├── lib/
│   │   ├── utils.ts
│   │   ├── constants.ts
│   │   └── validators.ts
│   ├── types/
│   │   ├── api.ts
│   │   └── global.d.ts
│   ├── utils/
│   └── styles/
│       ├── globals.css
│       └── tailwind.css
└── tests/
    ├── setup.ts
    └── e2e/
        └── auth.spec.ts
```

### 2.2 Key Files

#### services/api/client.ts
```typescript
import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1',
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
  timeout: 30000,
});

// Request interceptor
apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  config.headers['X-Correlation-ID'] = crypto.randomUUID();
  return config;
});

// Response interceptor
apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean };
    
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        await refreshAccessToken();
        return apiClient.request(originalRequest);
      } catch {
        // Redirect to login
        window.location.href = '/login';
      }
    }
    
    return Promise.reject(error);
  }
);

async function refreshAccessToken() {
  await apiClient.post('/auth/refresh');
}
```

#### hooks/useApi.ts
```typescript
import { useQuery, useMutation, useQueryClient, QueryKey } from '@tanstack/react-query';
import { apiClient } from '@/services/api/client';

export function useApiQuery<T>(key: QueryKey, url: string, params?: Record<string, unknown>) {
  return useQuery({
    queryKey: key,
    queryFn: () => apiClient.get<T>(url, { params }).then(r => r.data),
    staleTime: 30_000,
  });
}

export function useApiMutation<TData, TVariables>(url: string, method: 'post' | 'put' | 'patch' | 'delete' = 'post') {
  const queryClient = useQueryClient();
  
  return useMutation({
    mutationFn: (variables: TVariables) => 
      apiClient[method]<TData>(url, variables).then(r => r.data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['projects'] }); // Example
    },
  });
}
```

#### app/router.tsx
```typescript
import { createBrowserRouter } from 'react-router-dom';
import { MainLayout } from './layouts/MainLayout';
import { AuthLayout } from './layouts/AuthLayout';
import { LoginPage } from '@/features/authentication/pages/LoginPage';
import { RegisterPage } from '@/features/authentication/pages/RegisterPage';
import { DashboardPage } from '@/features/dashboard/pages/DashboardPage';
import { requireAuth } from './guards/requireAuth';

export const router = createBrowserRouter([
  {
    path: '/',
    element: <MainLayout />,
    children: [
      { index: true, element: <DashboardPage /> },
      // Protected routes added here
    ],
  },
  {
    path: '/auth',
    element: <AuthLayout />,
    children: [
      { path: 'login', element: <LoginPage /> },
      { path: 'register', element: <RegisterPage /> },
    ],
  },
]);
```

---

## 3. Database Design

### 3.1 Flyway Migration V1
```sql
-- V1__initial_schema.sql

-- Enable extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Function for current tenant (RLS)
CREATE OR REPLACE FUNCTION current_tenant_id() RETURNS UUID AS $$
    SELECT NULLIF(current_setting('app.current_tenant', true), '')::UUID;
$$ LANGUAGE sql STABLE;

-- Platform admin check
CREATE OR REPLACE FUNCTION is_platform_admin() RETURNS BOOLEAN AS $$
    SELECT COALESCE(current_setting('app.is_platform_admin', true)::BOOLEAN, FALSE);
$$ LANGUAGE sql STABLE;

-- Organizations (Tenants)
CREATE TABLE organizations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(200) NOT NULL,
    legal_name VARCHAR(300),
    registration_number VARCHAR(100),
    website VARCHAR(500),
    email VARCHAR(255),
    phone VARCHAR(50),
    address TEXT,
    city VARCHAR(100),
    country CHAR(2) DEFAULT 'FR',
    subscription_plan VARCHAR(50) NOT NULL DEFAULT 'TRIAL',
    subscription_status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    subscription_ends_at TIMESTAMPTZ,
    settings JSONB NOT NULL DEFAULT '{}',
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_organizations_status ON organizations(status);

-- Users
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(50),
    avatar_url VARCHAR(500),
    locale VARCHAR(10) DEFAULT 'en',
    timezone VARCHAR(50) DEFAULT 'UTC',
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    email_verified_at TIMESTAMPTZ,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED', 'DELETED')),
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);

-- Organization Memberships
CREATE TABLE organization_memberships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'PENDING', 'REVOKED')),
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    left_at TIMESTAMPTZ,
    UNIQUE (organization_id, user_id)
);

CREATE INDEX idx_org_memberships_user ON organization_memberships(user_id);
CREATE INDEX idx_org_memberships_org_status ON organization_memberships(organization_id, status);

-- Roles
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    level VARCHAR(20) NOT NULL CHECK (level IN ('PLATFORM', 'ORGANIZATION')),
    is_system BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Permissions
CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    resource VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Role-Permission Mapping
CREATE TABLE role_permissions (
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- Membership-Role Mapping
CREATE TABLE membership_roles (
    membership_id UUID NOT NULL REFERENCES organization_memberships(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_by UUID REFERENCES users(id),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (membership_id, role_id)
);

-- Refresh Tokens
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL,
    family_id UUID NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    replaced_by_token_id UUID REFERENCES refresh_tokens(id),
    user_agent TEXT,
    ip_address INET,
    UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_family ON refresh_tokens(family_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at) WHERE revoked_at IS NULL;

-- Invitations
CREATE TABLE invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email VARCHAR(255) NOT NULL,
    role_ids UUID[] NOT NULL DEFAULT '{}',
    invited_by UUID NOT NULL REFERENCES users(id),
    token_hash VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'EXPIRED', 'REVOKED')),
    expires_at TIMESTAMPTZ NOT NULL,
    accepted_at TIMESTAMPTZ,
    accepted_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (organization_id, email, status) WHERE status = 'PENDING'
);

CREATE INDEX idx_invitations_token ON invitations(token_hash);
CREATE INDEX idx_invitations_email ON invitations(email);

-- Audit Logs
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    actor_id UUID REFERENCES users(id),
    action VARCHAR(50) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id UUID,
    resource_reference VARCHAR(300),
    metadata JSONB NOT NULL DEFAULT '{}',
    ip_address INET,
    user_agent TEXT,
    timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    success BOOLEAN NOT NULL DEFAULT TRUE,
    failure_reason TEXT
);

CREATE INDEX idx_audit_logs_tenant ON audit_logs(tenant_id);
CREATE INDEX idx_audit_logs_actor ON audit_logs(actor_id);
CREATE INDEX idx_audit_logs_resource ON audit_logs(resource_type, resource_id);
CREATE INDEX idx_audit_logs_timestamp ON audit_logs(timestamp DESC);

-- Enable RLS on tenant-owned tables
ALTER TABLE organization_memberships ENABLE ROW LEVEL SECURITY;
ALTER TABLE roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE membership_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE invitations ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;

-- RLS Policies
CREATE POLICY tenant_isolation ON organization_memberships
    USING (organization_id = current_tenant_id() OR is_platform_admin())
    WITH CHECK (organization_id = current_tenant_id() OR is_platform_admin());

CREATE POLICY tenant_isolation ON roles
    USING (is_platform_admin() OR level = 'ORGANIZATION')
    WITH CHECK (is_platform_admin());

CREATE POLICY tenant_isolation ON permissions
    USING (true)
    WITH CHECK (is_platform_admin());

CREATE POLICY tenant_isolation ON role_permissions
    USING (true)
    WITH CHECK (is_platform_admin());

CREATE POLICY tenant_isolation ON membership_roles
    USING (EXISTS (
        SELECT 1 FROM organization_memberships om 
        WHERE om.id = membership_roles.membership_id 
        AND (om.organization_id = current_tenant_id() OR is_platform_admin())
    ))
    WITH CHECK (EXISTS (
        SELECT 1 FROM organization_memberships om 
        WHERE om.id = membership_roles.membership_id 
        AND om.organization_id = current_tenant_id()
    ));

CREATE POLICY tenant_isolation ON refresh_tokens
    USING (EXISTS (
        SELECT 1 FROM users u 
        JOIN organization_memberships om ON om.user_id = u.id 
        WHERE u.id = refresh_tokens.user_id 
        AND (om.organization_id = current_tenant_id() OR is_platform_admin())
    ))
    WITH CHECK (EXISTS (
        SELECT 1 FROM users u 
        JOIN organization_memberships om ON om.user_id = u.id 
        WHERE u.id = refresh_tokens.user_id 
        AND om.organization_id = current_tenant_id()
    ));

CREATE POLICY tenant_isolation ON invitations
    USING (organization_id = current_tenant_id() OR is_platform_admin())
    WITH CHECK (organization_id = current_tenant_id() OR is_platform_admin());

CREATE POLICY tenant_isolation ON audit_logs
    USING (tenant_id = current_tenant_id() OR is_platform_admin())
    WITH CHECK (tenant_id = current_tenant_id() OR is_platform_admin());

-- Reference data
INSERT INTO roles (code, name, level, description) VALUES
('PLATFORM_ADMIN', 'Platform Administrator', 'PLATFORM', 'Full system access across all organizations'),
('ORGANIZATION_OWNER', 'Organization Owner', 'ORGANIZATION', 'Firm leadership with full organization access'),
('ORGANIZATION_ADMIN', 'Organization Administrator', 'ORGANIZATION', 'Operational management within organization'),
('ACCOUNT_EXECUTIVE', 'Account Executive', 'ORGANIZATION', 'Sales and business development'),
('PROJECT_MANAGER', 'Project Manager', 'ORGANIZATION', 'Project delivery and team coordination'),
('CONSULTANT', 'Consultant', 'ORGANIZATION', 'Billable delivery work'),
('DELIVERY_MANAGER', 'Delivery Manager', 'ORGANIZATION', 'Resource management and capacity planning'),
('FINANCE_MANAGER', 'Finance Manager', 'ORGANIZATION', 'Revenue, invoicing, profitability'),
('CLIENT_USER', 'Client User', 'ORGANIZATION', 'Client portal access only'),
('VIEWER', 'Viewer', 'ORGANIZATION', 'Read-only access');

INSERT INTO permissions (code, name, resource, action) VALUES
('PROJECT_READ', 'Read Projects', 'PROJECT', 'READ'),
('PROJECT_CREATE', 'Create Projects', 'PROJECT', 'CREATE'),
('PROJECT_UPDATE', 'Update Projects', 'PROJECT', 'UPDATE'),
('PROJECT_DELETE', 'Delete Projects', 'PROJECT', 'DELETE'),
('CLIENT_READ', 'Read Clients', 'CLIENT', 'READ'),
('CLIENT_CREATE', 'Create Clients', 'CLIENT', 'CREATE'),
('CLIENT_UPDATE', 'Update Clients', 'CLIENT', 'UPDATE'),
('CLIENT_DELETE', 'Delete Clients', 'CLIENT', 'DELETE'),
('OPPORTUNITY_READ', 'Read Opportunities', 'OPPORTUNITY', 'READ'),
('OPPORTUNITY_CREATE', 'Create Opportunities', 'OPPORTUNITY', 'CREATE'),
('OPPORTUNITY_UPDATE', 'Update Opportunities', 'OPPORTUNITY', 'UPDATE'),
('OPPORTUNITY_DELETE', 'Delete Opportunities', 'OPPORTUNITY', 'DELETE'),
('FINANCIAL_READ', 'Read Financial Data', 'FINANCIAL', 'READ'),
('FINANCIAL_MANAGE', 'Manage Financial Data', 'FINANCIAL', 'MANAGE'),
('USER_INVITE', 'Invite Users', 'USER', 'INVITE'),
('ORGANIZATION_MANAGE', 'Manage Organization', 'ORGANIZATION', 'MANAGE'),
('REPORT_READ', 'Read Reports', 'REPORT', 'READ');

-- Default role-permission mappings (simplified)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ORGANIZATION_OWNER' AND p.code IN ('PROJECT_READ','PROJECT_CREATE','PROJECT_UPDATE','CLIENT_READ','CLIENT_CREATE','CLIENT_UPDATE','OPPORTUNITY_READ','OPPORTUNITY_CREATE','OPPORTUNITY_UPDATE','FINANCIAL_READ','FINANCIAL_MANAGE','USER_INVITE','ORGANIZATION_MANAGE','REPORT_READ');
```

---

## 4. Configuration Files

### 4.1 Backend: application.yml
```yaml
spring:
  application:
    name: consultflow
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}
  datasource:
    url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/consultflow}
    username: ${SPRING_DATASOURCE_USERNAME:consultflow}
    password: ${SPRING_DATASOURCE_PASSWORD:consultflow}
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      idle-timeout: 300000
      max-lifetime: 1200000
      connection-timeout: 20000
      leak-detection-threshold: 60000
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        format_sql: true
        use_sql_comments: true
        jdbc:
          time_zone: UTC
    open-in-view: false
  flyway:
    enabled: true
    baseline-on-migrate: true
    locations: classpath:db/migration
  mail:
    host: ${MAIL_HOST:localhost}
    port: ${MAIL_PORT:1025}
    username: ${MAIL_USERNAME:}
    password: ${MAIL_PASSWORD:}
    properties:
      mail:
        smtp:
          auth: false
          starttls:
            enable: false
  servlet:
    multipart:
      max-file-size: 50MB
      max-request-size: 50MB

server:
  port: 8080
  servlet:
    context-path: /api
  error:
    include-stacktrace: never
    include-message: always

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
      base-path: /actuator
  endpoint:
    health:
      probes:
        enabled: true
      show-details: when-authorized
  health:
    db:
      enabled: true
    diskspace:
      enabled: true
  metrics:
    export:
      prometheus:
        enabled: true
  info:
    git:
      mode: full

logging:
  level:
    com.consultflow: DEBUG
    org.springframework.security: DEBUG
    org.hibernate.SQL: DEBUG
    org.hibernate.orm.jdbc.bind: TRACE
  pattern:
    correlation: '[%X{correlationId:-}] '

consultflow:
  jwt:
    secret: ${JWT_SECRET:dev-secret-change-in-production-min-256-bits}
    access-token-expiry: ${JWT_ACCESS_TOKEN_EXPIRY:900000}
    refresh-token-expiry: ${JWT_REFRESH_TOKEN_EXPIRY:604800000}
    issuer: consultflow
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173,http://localhost:3000}
  storage:
    rustfs:
      endpoint: ${RUSTFS_ENDPOINT:http://localhost:9000}
      access-key: ${RUSTFS_ACCESS_KEY:rustfsadmin}
      secret-key: ${RUSTFS_SECRET_KEY:rustfsadmin}
      bucket: ${RUSTFS_BUCKET:consultflow}
  frontend:
    url: ${FRONTEND_URL:http://localhost:5173}
```

### 4.2 Frontend: vite.config.ts
```typescript
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: true,
    rollupOptions: {
      output: {
        manualChunks: {
          vendor: ['react', 'react-dom', 'react-router-dom'],
          query: ['@tanstack/react-query'],
          ui: ['@radix-ui/react-dialog', '@radix-ui/react-dropdown-menu'],
        },
      },
    },
  },
});
```

### 4.3 Docker Compose
```yaml
# docker-compose.yml
version: '3.8'

services:
  postgres:
    image: postgres:16-alpine
    container_name: consultflow-postgres
    environment:
      POSTGRES_DB: consultflow
      POSTGRES_USER: consultflow
      POSTGRES_PASSWORD: consultflow
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U consultflow -d consultflow"]
      interval: 10s
      timeout: 5s
      retries: 5

  rustfs:
    image: rustfs/rustfs:latest
    container_name: consultflow-rustfs
    command: server /data --console-address ":9001"
    environment:
      RUSTFS_ROOT_USER: rustfsadmin
      RUSTFS_ROOT_PASSWORD: rustfsadmin
    ports:
      - "9000:9000"
      - "9001:9001"
    volumes:
      - rustfs_data:/data
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:9000/healthz"]
      interval: 30s
      timeout: 20s
      retries: 3

  mailpit:
    image: axllent/mailpit:latest
    container_name: consultflow-mailpit
    ports:
      - "1025:1025"
      - "8025:8025"
    healthcheck:
      test: ["CMD", "wget", "-q", "--spider", "http://localhost:8025"]
      interval: 30s
      timeout: 10s
      retries: 3

  backend:
    build:
      context: ./consultflow-backend
      dockerfile: Dockerfile.dev
    container_name: consultflow-backend
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/consultflow
      SPRING_DATASOURCE_USERNAME: consultflow
      SPRING_DATASOURCE_PASSWORD: consultflow
      RUSTFS_ENDPOINT: http://rustfs:9000
      RUSTFS_ACCESS_KEY: rustfsadmin
      RUSTFS_SECRET_KEY: rustfsadmin
      MAIL_HOST: mailpit
      MAIL_PORT: 1025
      JWT_SECRET: dev-secret-change-in-production-min-256-bits
      CORS_ALLOWED_ORIGINS: http://localhost:5173
    ports:
      - "8080:8080"
    depends_on:
      postgres:
        condition: service_healthy
      rustfs:
        condition: service_healthy
      mailpit:
        condition: service_healthy
    volumes:
      - ./consultflow-backend:/app
      - maven_cache:/root/.m2
    command: mvn spring-boot:run -Dspring-boot.run.jvmArguments="-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"

  frontend:
    build:
      context: ./consultflow-frontend
      dockerfile: Dockerfile.dev
    container_name: consultflow-frontend
    environment:
      VITE_API_BASE_URL: http://localhost:8080/api/v1
    ports:
      - "5173:5173"
    depends_on:
      - backend
    volumes:
      - ./consultflow-frontend:/app
      - /app/node_modules
    command: npm run dev -- --host

volumes:
  postgres_data:
  rustfs_data:
  maven_cache:
```

### 4.4 Backend Dockerfile.dev
```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn dependency:go-offline -B

FROM maven:3.9-eclipse-temurin-21
WORKDIR /app
COPY --from=builder /root/.m2 /root/.m2
COPY pom.xml .
COPY src ./src
EXPOSE 8080 5005
CMD ["mvn", "spring-boot:run", "-Dspring-boot.run.jvmArguments=-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"]
```

### 4.5 Frontend Dockerfile.dev
```dockerfile
FROM node:20-alpine
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
EXPOSE 5173
CMD ["npm", "run", "dev", "--", "--host"]
```

---

## 5. API Contracts (Foundation)

### 5.1 Health Endpoints
```
GET /actuator/health/liveness
Response: 200 OK { "status": "UP" }

GET /actuator/health/readiness
Response: 200 OK { "status": "UP", "components": { "db": "UP", "rustfs": "UP" } }
```

### 5.2 OpenAPI
```
GET /v3/api-docs
GET /v3/api-docs.yaml
GET /swagger-ui.html
```

---

## 6. Test Strategy

### 6.1 Backend Tests
- **ArchitectureTest**: ArchUnit rules (module boundaries, annotations, naming)
- **TenantContextTest**: ThreadLocal behavior, cleanup
- **CorrelationIdTest**: Generation, propagation, MDC integration
- **GlobalExceptionHandlerTest**: All exception types → ProblemDetail
- **ConsultFlowApplicationTest**: Context loads

### 6.2 Frontend Tests
- **ApiClientTest**: Interceptors, error handling, token refresh
- **AuthProviderTest**: Login, logout, token storage
- **LoginFormTest**: Validation, submission, error display
- **E2E Login Flow**: Playwright test for login page

---

## 7. Security Considerations

1. **JWT Secret**: Minimum 256 bits, rotated via environment variable
2. **Refresh Tokens**: HttpOnly, Secure, SameSite=Strict cookies
3. **CORS**: Restricted to configured origins only
4. **Security Headers**: CSP, HSTS, X-Frame-Options, Referrer-Policy
5. **Rate Limiting**: To be added in identity module
6. **Audit Logging**: Correlation ID in all logs, no sensitive data

---

## 8. Observability

1. **Logs**: JSON format with correlationId, level, timestamp, logger, message
2. **Metrics**: JVM, HTTP server requests, DB pool, cache, custom business metrics
3. **Health**: Liveness (process alive), Readiness (DB + RustFS reachable)
4. **Tracing**: OpenTelemetry ready (correlation ID propagation)

---

## 9. Acceptance Criteria Verification

| AC | Verification Method |
|----|---------------------|
| AC-F-01-01 to 04 | Run ArchUnit tests |
| AC-F-02-01 to 04 | `mvn dependency:tree`, `npm ls` |
| AC-F-03-01 to 05 | `curl localhost:8080/actuator/health`, `curl localhost:8080/v3/api-docs` |
| AC-F-04-01 to 05 | `docker-compose up`, check Flyway logs, run integration test |
| AC-F-05-01 to 05 | `docker-compose up -d`, verify all containers healthy |
| AC-F-06-01 to 05 | Unit tests for GlobalExceptionHandler |
| AC-F-07-01 to 05 | Integration test with correlation ID header |
| AC-F-08-01 to 05 | OpenAPI spec validation, Swagger UI loads |
| AC-F-09-01 to 05 | `curl /actuator/health/liveness`, `/readiness`, `/prometheus` |
| AC-F-10-01 to 05 | Security config review, integration test auth flow |
| AC-F-11-01 to 05 | `mvn verify`, `npm run test`, `npm run test:e2e` |
| AC-F-12-01 to 05 | CI pipeline runs all checks |

---

## 10. Definition of Done

- [ ] Backend compiles and starts on port 8080
- [ ] Frontend compiles and starts on port 5173
- [ ] Docker Compose stack starts with all services healthy
- [ ] Flyway migrations apply successfully
- [ ] Health endpoints return UP
- [ ] OpenAPI spec accessible and valid
- [ ] Swagger UI loads
- [ ] Global exception handler returns RFC 9457 responses
- [ ] Correlation ID propagated through request/response
- [ ] Structured JSON logs produced
- [ ] Security filter chain configured (public endpoints accessible, others 401)
- [ ] All unit tests pass
- [ ] All integration tests pass (Testcontainers)
- [ ] ArchUnit tests pass
- [ ] Frontend typecheck, lint, unit tests pass
- [ ] CI pipeline configured and passing
- [ ] Documentation updated (README, ARCHITECTURE.md)