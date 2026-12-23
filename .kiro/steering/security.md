# ConsultFlow - Security Steering Document

## Security Principles

1. **Defense in Depth** - Multiple layers of protection
2. **Zero Trust** - Never trust, always verify
3. **Least Privilege** - Minimum access necessary
4. **Secure by Default** - Safe configuration out of the box
5. **Fail Securely** - Errors don't expose sensitive data
6. **Audit Everything** - Traceability for compliance

---

## Authentication

### JWT Access Tokens
- **Algorithm**: RS256 (asymmetric) - public key for verification, private for signing
- **Expiry**: 15 minutes (900 seconds)
- **Claims**:
  ```json
  {
    "sub": "user-id",
    "tid": "tenant-id",
    "org": "organization-id",
    "roles": ["ORGANIZATION_ADMIN", "PROJECT_MANAGER"],
    "permissions": ["PROJECT_READ", "PROJECT_CREATE", ...],
    "iat": 1234567890,
    "exp": 1234568790,
    "jti": "unique-token-id"
  }
  ```
- **Storage**: Memory only (React state), never localStorage/sessionStorage
- **Transmission**: Authorization: Bearer header

### Refresh Tokens
- **Rotation**: New refresh token issued on each use, old revoked
- **Expiry**: 7 days (604800 seconds)
- **Storage**: HttpOnly, Secure, SameSite=Strict cookie
- **Revocation**: Immediate on logout, password change, security event
- **Reuse Detection**: If reused → revoke entire token family, force re-login

### Token Flow
```
Login Request
  → Validate credentials
  → Generate access token (15min) + refresh token (7d)
  → Set refresh token in HttpOnly cookie
  → Return access token in response body
  → Client stores access token in memory

API Request
  → Authorization: Bearer <access_token>
  → Validate signature, expiry, claims
  → Extract tenant_id, roles, permissions
  → Set TenantContext

Token Refresh (silent, before expiry)
  → POST /api/v1/auth/refresh (with cookie)
  → Validate refresh token, check revocation
  → Rotate: issue new access + new refresh
  → Set new refresh cookie
  → Return new access token
```

### Password Security
- **Hashing**: Argon2id (preferred) or BCrypt (min cost 12)
- **Policy**: Min 12 chars, no common passwords (check against HaveIBeenPwned)
- **Reset**: Time-limited (1hr), single-use tokens, rate-limited

### Session Management
- **Concurrent Sessions**: Configurable limit (default 5)
- **Idle Timeout**: 30 minutes (extend on activity)
- **Absolute Timeout**: 8 hours (force re-auth)
- **Device Tracking**: Fingerprint for anomaly detection

---

## Authorization

### Role-Based Access Control (RBAC)

#### Roles (Hierarchical)
| Role | Level | Description |
|------|-------|-------------|
| PLATFORM_ADMIN | Platform | System-wide administration |
| ORGANIZATION_OWNER | Organization | Firm leadership, billing, all access |
| ORGANIZATION_ADMIN | Organization | User mgmt, settings, full org access |
| ACCOUNT_EXECUTIVE | Organization | Sales, clients, opportunities |
| PROJECT_MANAGER | Organization | Projects, tasks, team, governance |
| CONSULTANT | Organization | Assigned project work, diagnostics |
| DELIVERY_MANAGER | Organization | Resources, capacity, cross-project |
| FINANCE_MANAGER | Organization | Revenue, invoices, profitability |
| CLIENT_USER | Organization | Client portal only (restricted) |
| VIEWER | Organization | Read-only, assigned resources |

#### Permissions (Resource-Action)
```
CLIENT_READ, CLIENT_CREATE, CLIENT_UPDATE, CLIENT_DELETE, CLIENT_ARCHIVE
CONTACT_READ, CONTACT_CREATE, CONTACT_UPDATE, CONTACT_DELETE
OPPORTUNITY_READ, OPPORTUNITY_CREATE, OPPORTUNITY_UPDATE, OPPORTUNITY_DELETE, OPPORTUNITY_CONVERT
PROJECT_READ, PROJECT_CREATE, PROJECT_UPDATE, PROJECT_DELETE, PROJECT_ARCHIVE
TASK_READ, TASK_CREATE, TASK_UPDATE, TASK_DELETE, TASK_ASSIGN
MILESTONE_READ, MILESTONE_CREATE, MILESTONE_UPDATE, MILESTONE_DELETE
DIAGNOSTIC_READ, DIAGNOSTIC_CREATE, DIAGNOSTIC_UPDATE, DIAGNOSTIC_DELETE, DIAGNOSTIC_REPORT
GAP_ANALYSIS_READ, GAP_ANALYSIS_CREATE, GAP_ANALYSIS_UPDATE
PROCESS_READ, PROCESS_CREATE, PROCESS_UPDATE, PROCESS_DELETE
INFORMATION_SYSTEM_READ, INFORMATION_SYSTEM_CREATE, INFORMATION_SYSTEM_UPDATE, INFORMATION_SYSTEM_DELETE
DEPLOYMENT_READ, DEPLOYMENT_CREATE, DEPLOYMENT_UPDATE, DEPLOYMENT_DELETE
OPERATING_MODEL_READ, OPERATING_MODEL_CREATE, OPERATING_MODEL_UPDATE
MEETING_READ, MEETING_CREATE, MEETING_UPDATE, MEETING_DELETE, MEETING_MINUTES
ACTION_READ, ACTION_CREATE, ACTION_UPDATE, ACTION_DELETE
RISK_READ, RISK_CREATE, RISK_UPDATE, RISK_DELETE, RISK_ESCALATE
ISSUE_READ, ISSUE_CREATE, ISSUE_UPDATE, ISSUE_DELETE, ISSUE_ESCALATE
CONTRACT_READ, CONTRACT_CREATE, CONTRACT_UPDATE, CONTRACT_DELETE, CONTRACT_MANAGE
QUOTE_READ, QUOTE_CREATE, QUOTE_UPDATE, QUOTE_DELETE, QUOTE_ISSUE
INVOICE_READ, INVOICE_CREATE, INVOICE_UPDATE, INVOICE_DELETE, INVOICE_ISSUE, INVOICE_PAYMENT
FINANCIAL_READ, FINANCIAL_MANAGE, FINANCIAL_REPORT
DOCUMENT_READ, DOCUMENT_CREATE, DOCUMENT_UPDATE, DOCUMENT_DELETE, DOCUMENT_DOWNLOAD
USER_INVITE, USER_REMOVE, USER_ROLE_ASSIGN
ORGANIZATION_READ, ORGANIZATION_UPDATE, ORGANIZATION_SETTINGS
REPORT_READ, REPORT_EXPORT
AUDIT_READ
```

#### Role-Permission Mapping (Default)
| Role | Key Permissions |
|------|-----------------|
| PLATFORM_ADMIN | All permissions across all organizations |
| ORGANIZATION_OWNER | All org permissions + ORGANIZATION_SETTINGS, USER_INVITE, FINANCIAL_MANAGE |
| ORGANIZATION_ADMIN | All org permissions except FINANCIAL_MANAGE, ORGANIZATION_SETTINGS |
| ACCOUNT_EXECUTIVE | CLIENT_*, CONTACT_*, OPPORTUNITY_*, PROJECT_READ, REPORT_READ |
| PROJECT_MANAGER | PROJECT_*, TASK_*, MILESTONE_*, RISK_*, ISSUE_*, MEETING_*, ACTION_*, DOCUMENT_* |
| CONSULTANT | PROJECT_READ, TASK_READ, TASK_UPDATE (own), DIAGNOSTIC_*, PROCESS_*, DOCUMENT_READ |
| DELIVERY_MANAGER | PROJECT_READ, TASK_READ, RESOURCE_*, REPORT_READ |
| FINANCE_MANAGER | FINANCIAL_*, QUOTE_*, INVOICE_*, CONTRACT_READ, PROJECT_READ, CLIENT_READ |
| CLIENT_USER | CLIENT_PORTAL_PROJECT_READ, CLIENT_PORTAL_DOCUMENT_READ, MEETING_READ (shared) |
| VIEWER | *_READ on assigned resources |

### Permission Evaluation

```java
// PermissionEvaluator implementation
@Component
public class ConsultFlowPermissionEvaluator implements PermissionEvaluator {
    
    @Override
    public boolean hasPermission(Authentication auth, Object targetId, String targetType, Object permission) {
        // 1. Check platform admin
        if (hasRole(auth, "PLATFORM_ADMIN")) return true;
        
        // 2. Extract tenant from auth
        var tenantId = getTenantId(auth);
        if (tenantId == null) return false;
        
        // 3. Check target belongs to tenant
        if (!resourceOwnershipService.belongsToTenant(targetType, targetId, tenantId)) {
            return false; // Cross-tenant access denied
        }
        
        // 4. Check user has permission in this organization
        var userId = getUserId(auth);
        var orgId = getOrganizationId(auth);
        return permissionService.userHasPermissionInOrg(userId, orgId, permission.toString());
    }
    
    @Override
    public boolean hasPermission(Authentication auth, Object target, Object permission) {
        // For domain objects
        if (target instanceof TenantAware tenantAware) {
            return hasPermission(auth, tenantAware.getId(), tenantAware.getClass().getSimpleName(), permission);
        }
        return false;
    }
}
```

### Controller Security
```java
@RestController
@RequestMapping("/api/v1/projects")
@PreAuthorize("hasRole('ORGANIZATION_ADMIN') or hasRole('PROJECT_MANAGER') or hasRole('CONSULTANT')")
public class ProjectController {
    
    @GetMapping
    @PreAuthorize("hasPermission(null, 'PROJECT_READ')")
    public Page<ProjectDto> listProjects(Pageable pageable) { ... }
    
    @GetMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'PROJECT_READ')")
    public ProjectDto getProject(@PathVariable UUID id) { ... }
    
    @PostMapping
    @PreAuthorize("hasPermission(null, 'PROJECT_CREATE')")
    public ProjectDto createProject(@Valid @RequestBody CreateProjectRequest request) { ... }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'PROJECT_UPDATE')")
    public ProjectDto updateProject(@PathVariable UUID id, @Valid @RequestBody UpdateProjectRequest request) { ... }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasPermission(#id, 'PROJECT_DELETE')")
    public void deleteProject(@PathVariable UUID id) { ... }
}
```

### Service-Layer Authorization (Defense in Depth)
```java
@ApplicationService
@RequiredArgsConstructor
public class ProjectApplicationService {
    private final AuthorizationService authz;
    
    public ProjectDto updateProject(ProjectId id, UpdateProjectCommand command) {
        // Explicit check - fails if not authorized
        authz.requirePermission(command.getActorId(), id, "PROJECT_UPDATE");
        
        var project = projectRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Project", id));
        
        // Business logic
        project.updateDetails(command);
        projectRepository.save(project);
        
        return ProjectDto.from(project);
    }
}
```

---

## Multi-Tenant Isolation

### Database Level
```sql
-- Every tenant-owned table
CREATE TABLE projects (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES organizations(id),
    ...
);

-- Index for tenant queries
CREATE INDEX idx_projects_tenant_id ON projects(tenant_id);

-- Row Level Security (Defense in Depth)
ALTER TABLE projects ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation ON projects
    USING (tenant_id = current_setting('app.current_tenant')::uuid);
```

### Application Level
```java
// TenantContext - ThreadLocal holder
public final class TenantContext {
    private static final ThreadLocal<TenantId> TENANT_ID = new ThreadLocal<>();
    
    public static void setTenantId(TenantId tenantId) {
        TENANT_ID.set(tenantId);
    }
    
    public static TenantId getTenantId() {
        TenantId id = TENANT_ID.get();
        if (id == null) throw new IllegalStateException("Tenant context not set");
        return id;
    }
    
    public static void clear() { TENANT_ID.remove(); }
}

// Base Repository - Auto-applies tenant filter
@NoRepositoryBean
public interface TenantAwareRepository<T, ID> extends JpaRepository<T, ID> {
    @Query("SELECT e FROM #{#entityName} e WHERE e.tenantId = :tenantId")
    List<T> findAllByTenantId(@Param("tenantId") TenantId tenantId);
    
    @Query("SELECT e FROM #{#entityName} e WHERE e.id = :id AND e.tenantId = :tenantId")
    Optional<T> findByIdAndTenantId(@Param("id") ID id, @Param("tenantId") TenantId tenantId);
}

// Filter - Sets context from authenticated user
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TenantResolutionFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()) {
                var tenantId = extractTenantId(auth);
                TenantContext.setTenantId(tenantId);
                // Also set for RLS
                JdbcTemplate.execute("SET LOCAL app.current_tenant = ?", tenantId.value().toString());
            }
            chain.doFilter(req, res);
        } finally {
            TenantContext.clear();
        }
    }
}
```

### Critical Rules
1. **NEVER** accept `tenant_id` from request body, query param, or path variable
2. **ALWAYS** resolve from authenticated principal's organization membership
3. **ALL** repository queries must include tenant filter (base class enforces)
4. **INTEGRATION TESTS** must verify cross-tenant isolation for every entity

---

## Data Protection

### Encryption
| Data | At Rest | In Transit |
|------|---------|------------|
| Passwords | Argon2id/BCrypt | TLS 1.3 |
| Refresh Tokens | Hashed (SHA-256) | TLS 1.3 + HttpOnly Cookie |
| PII (Names, Emails) | Application-level encryption (future) | TLS 1.3 |
| Documents | RustFS SSE-S3 / SSE-C | TLS 1.3 |
| Database | Transparent (cloud managed) | TLS 1.3 |
| Backups | Encrypted | N/A |

### Secrets Management
- **Never** in code, config files, Docker images, CI logs
- **Development**: `.env` (gitignored), `.env.example` committed
- **Production**: Vault / AWS Secrets Manager / Kubernetes Secrets
- **Rotation**: Automated for JWT keys, DB passwords, API keys

### PII Handling
- Minimize collection
- Encrypt sensitive fields (future: `@Encrypted` annotation)
- Audit log access to PII
- Right to erasure (GDPR) - soft delete + anonymization

---

## Input Validation & Injection Prevention

### Validation Layers
1. **Frontend**: Zod schemas (UX, not security)
2. **Controller**: `@Valid` + Bean Validation annotations
3. **Application**: Command validation, business rules
4. **Domain**: Aggregate invariants, value object constraints
5. **Database**: Check constraints, foreign keys, NOT NULL

### SQL Injection
- **Only** parameterized queries (JPA, Spring Data, JdbcTemplate)
- **No** string concatenation in queries
- **No** native SQL with user input

### XSS Prevention
- **Backend**: No HTML in API responses (JSON only)
- **Frontend**: React auto-escapes, `dangerouslySetInnerHTML` forbidden
- **Content Security Policy**: Strict CSP headers

### File Upload Security
```java
// Validation
@Component
public class FileUploadValidator {
    private static final Set<String> ALLOWED_TYPES = Set.of(
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "image/png", "image/jpeg", "image/gif",
        "text/plain", "text/csv"
    );
    private static final long MAX_SIZE = 50 * 1024 * 1024; // 50MB
    
    public void validate(MultipartFile file) {
        if (file.getSize() > MAX_SIZE) throw new FileTooLargeException();
        if (!ALLOWED_TYPES.contains(file.getContentType())) throw new InvalidFileTypeException();
        
        // Magic number validation (apache tika)
        var detectedType = tika.detect(file.getInputStream());
        if (!ALLOWED_TYPES.contains(detectedType)) throw new InvalidFileTypeException();
    }
}

// Storage - Signed URLs for download
@Service
public class DocumentStorageService {
    public String generatePresignedDownloadUrl(Document document, User user) {
        // Verify access
        authz.requirePermission(user.getId(), document.getId(), "DOCUMENT_DOWNLOAD");
        
        // Generate time-limited (15 min) signed URL
        return rustfsClient.getPresignedObjectUrl(
            GetPresignedObjectUrlArgs.builder()
                .bucket(bucket)
                .object(document.getStorageKey())
                .expiry(15, TimeUnit.MINUTES)
                .build()
        );
    }
}
```

---

## Security Headers

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; " +
                    "script-src 'self'; " +
                    "style-src 'self' 'unsafe-inline'; " +
                    "img-src 'self' data: https:; " +
                    "font-src 'self'; " +
                    "connect-src 'self'; " +
                    "frame-ancestors 'none'; " +
                    "base-uri 'self'; " +
                    "form-action 'self'"
                ))
                .frameOptions(FrameOptionsConfig::DENY)
                .contentTypeOptions(ContentTypeOptionsConfig::disable)
                .httpStrictTransportSecurity(hsts -> hsts
                    .maxAgeInSeconds(31536000)
                    .includeSubdomains(true)
                    .preload(true)
                )
                .referrerPolicy(ReferrerPolicyConfig::strictOriginWhenCrossOrigin)
                .permissionsPolicy(policy -> policy.policyDirectives(
                    "geolocation=(), microphone=(), camera=()"
                ))
            )
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/v1/auth/**") // Stateless auth endpoints
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );
        return http.build();
    }
}
```

---

## Rate Limiting

```java
@Configuration
public class RateLimitConfig {
    
    @Bean
    public RateLimiter loginRateLimiter() {
        return RateLimiter.of("login", config -> config
            .limitRefreshPeriod(Duration.ofMinutes(15))
            .limitForPeriod(5)
            .timeout(Duration.ZERO)
        );
    }
    
    @Bean
    public RateLimiter apiRateLimiter() {
        return RateLimiter.of("api", config -> config
            .limitRefreshPeriod(Duration.ofMinutes(1))
            .limitForPeriod(100)
            .timeout(Duration.ofSeconds(1))
        );
    }
}

// Applied via Resilience4j or Spring Cloud Gateway
```

---

## Audit Logging

```java
@Entity
@Table(name = "audit_logs")
public class AuditLog {
    @Id UUID id;
    UUID tenantId;
    UUID actorId; // User who performed action
    String action; // CREATE, UPDATE, DELETE, LOGIN, LOGOUT, EXPORT, etc.
    String resourceType; // PROJECT, CLIENT, INVOICE, DOCUMENT
    UUID resourceId;
    String resourceReference; // Human-readable (project name, client name)
    @JdbcTypeCode(SqlTypes.JSON)
    Map<String, Object> metadata; // Changed fields, old/new values
    String ipAddress;
    String userAgent;
    Instant timestamp;
    boolean success;
    String failureReason;
}

// Aspect for automatic auditing
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {
    private final AuditLogRepository auditRepository;
    
    @Around("@annotation(Audited)")
    public Object audit(ProceedingJoinPoint pjp) throws Throwable {
        var annotation = getAnnotation(pjp, Audited.class);
        var start = Instant.now();
        boolean success = false;
        String failureReason = null;
        Object result = null;
        
        try {
            result = pjp.proceed();
            success = true;
            return result;
        } catch (Exception e) {
            failureReason = e.getMessage();
            throw e;
        } finally {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            var log = AuditLog.builder()
                .tenantId(TenantContext.getTenantId())
                .actorId(getUserId(auth))
                .action(annotation.action())
                .resourceType(annotation.resourceType())
                .resourceId(extractResourceId(pjp, result))
                .metadata(buildMetadata(pjp, result))
                .ipAddress(getClientIp())
                .userAgent(getUserAgent())
                .timestamp(start)
                .success(success)
                .failureReason(failureReason)
                .build();
            auditRepository.save(log);
        }
    }
}
```

### Audit Rules
- **Never** log: passwords, tokens, credit cards, full SSN, encryption keys
- **Always** log: authentication events, authorization failures, data exports, admin actions, financial operations
- **Retention**: 7 years minimum (configurable per regulation)

---

## Vulnerability Management

### Dependencies
- **OWASP Dependency Check** in CI pipeline
- **Fail build** on CVSS >= 7 (High/Critical)
- **Auto-update** via Dependabot with security label priority

### SAST/DAST
- **SpotBugs** + FindSecBugs in CI
- **Semgrep** rules for Spring/React patterns
- **Container scan** (Trivy) on image build

### Penetration Testing
- Annual third-party pentest
- Bug bounty program (future)

---

## Incident Response

### Security Events (Automated Detection)
- Multiple failed logins → Account lockout + alert
- Refresh token reuse → Revoke all user tokens + force re-auth + alert
- Cross-tenant access attempt → Block IP + alert + audit
- Privilege escalation attempt → Alert + audit
- Mass data export → Alert + audit

### Response Playbook
1. **Detect** → Alert (PagerDuty/Slack)
2. **Contain** → Revoke tokens, block IP, disable user
3. **Investigate** → Audit logs, access patterns
4. **Eradicate** → Patch vulnerability, rotate secrets
5. **Recover** → Restore service, verify integrity
6. **Postmortem** → Document, improve detection

---

## Compliance Considerations

| Regulation | Requirement | Implementation |
|------------|-------------|----------------|
| GDPR | Right to erasure | Anonymization job, audit trail |
| GDPR | Data portability | Export API (JSON/CSV) |
| GDPR | DPIA | Documented for high-risk processing |
| SOC 2 | Access control | RBAC, audit logs, reviews |
| SOC 2 | Encryption | TLS 1.3, at-rest encryption |
| ISO 27001 | Risk assessment | Annual, documented |
| ISO 27001 | Asset inventory | CMDB (future) |

---

## Security Checklist for Features

Before merging any feature:
- [ ] Authentication required (no anonymous endpoints except auth)
- [ ] Authorization checked (controller + service)
- [ ] Tenant isolation verified (integration test)
- [ ] Input validated (all layers)
- [ ] No sensitive data in logs
- [ ] No sensitive data in error responses
- [ ] File uploads validated (type, size, content)
- [ ] Downloads authorized (signed URLs)
- [ ] Audit logging for sensitive operations
- [ ] Rate limiting on auth/sensitive endpoints
- [ ] Security headers present
- [ ] Dependencies scanned
- [ ] Secrets not committed