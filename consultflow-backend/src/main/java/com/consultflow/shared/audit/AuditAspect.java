package com.consultflow.shared.audit;

import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import com.consultflow.shared.tenant.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Aspect for automatic audit logging of annotated methods.
 * <p>
 * Intercepts methods annotated with {@link Audited} and creates audit log entries
 * with actor, action, resource, and change metadata. Does not log sensitive data
 * such as passwords, tokens, or full credit card numbers.
 * <p>
 * Audit logs are persisted to the database via {@link AuditLogRepository}.
 */
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 10)
public class AuditAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditAspect.class);
    private final AuditLogRepository auditLogRepository;

    public AuditAspect(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Around("@annotation(com.consultflow.shared.audit.Audited)")
    public Object audit(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Audited audited = method.getAnnotation(Audited.class);

        Instant start = Instant.now();
        boolean success = false;
        String failureReason = null;
        Object result = null;

        try {
            result = joinPoint.proceed();
            success = true;
            return result;
        } catch (Exception e) {
            failureReason = e.getMessage();
            throw e;
        } finally {
            String correlationId = CorrelationIdFilter.getCorrelationId();
            TenantId tenantId = getCurrentTenantId();
            UserId actorId = getCurrentUserId();
            String ipAddress = getClientIpAddress();
            String userAgent = getUserAgent();
            UUID resourceId = extractResourceId(joinPoint, result, audited);

            Map<String, Object> metadata = buildMetadata(joinPoint, result, audited);
            metadata.put("correlationId", correlationId);

            // Persist audit log to database
            persistAuditLog(tenantId, actorId, audited.action(), audited.resourceType(),
                resourceId, extractResourceReference(joinPoint, result), metadata,
                ipAddress, userAgent, success, failureReason);

            // Also log for immediate visibility
            log.info("AUDIT: action={} resourceType={} resourceId={} actorId={} tenantId={} success={} correlationId={}",
                audited.action(),
                audited.resourceType(),
                resourceId,
                actorId != null ? actorId.toString() : "anonymous",
                tenantId != null ? tenantId.toString() : "unknown",
                success,
                correlationId
            );
        }
    }

    private void persistAuditLog(TenantId tenantId, UserId actorId, String action, String resourceType,
                                 UUID resourceId, String resourceReference, Map<String, Object> metadata,
                                 String ipAddress, String userAgent, boolean success, String failureReason) {
        try {
            // Skip if no tenant context (e.g., platform-level operations without tenant)
            if (tenantId == null) {
                log.debug("Skipping audit log persistence - no tenant context");
                return;
            }

            AuditLog auditLog = new AuditLog(
                tenantId, actorId, action, resourceType,
                resourceId, resourceReference, metadata,
                ipAddress, userAgent, success, failureReason
            );

            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            // Log but don't fail the original operation
            log.error("Failed to persist audit log: {}", e.getMessage(), e);
        }
    }

    private TenantId getCurrentTenantId() {
        try {
            return TenantContext.getTenantIdOrNull();
        } catch (IllegalStateException e) {
            return null;
        }
    }

    private UserId getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof com.consultflow.shared.security.auth.UserPrincipal principal) {
            return principal.userId();
        }
        return null;
    }

    private String getClientIpAddress() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            String xForwardedFor = request.getHeader("X-Forwarded-For");
            if (xForwardedFor != null && !xForwardedFor.isBlank()) {
                return xForwardedFor.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        }
        return "unknown";
    }

    private String getUserAgent() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            return attrs.getRequest().getHeader("User-Agent");
        }
        return "unknown";
    }

    private UUID extractResourceId(ProceedingJoinPoint joinPoint, Object result, Audited audited) {
        // Try to extract from method parameters
        Object[] args = joinPoint.getArgs();
        for (Object arg : args) {
            if (arg instanceof com.consultflow.shared.domain.valueobject.TenantId) {
                continue; // Skip tenant ID
            }
            if (arg != null && arg.getClass().getSimpleName().endsWith("Id")) {
                try {
                    return UUID.fromString(arg.toString());
                } catch (Exception ignored) {
                }
            }
        }
        // Try to extract from result
        if (result != null && result.getClass().getSimpleName().endsWith("Dto")) {
            try {
                var idMethod = result.getClass().getMethod("id");
                Object id = idMethod.invoke(result);
                if (id instanceof UUID) {
                    return (UUID) id;
                }
                return UUID.fromString(id.toString());
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String extractResourceReference(ProceedingJoinPoint joinPoint, Object result) {
        // Try to extract a human-readable reference from result
        if (result != null) {
            try {
                var refMethod = result.getClass().getMethod("getReference");
                return (String) refMethod.invoke(result);
            } catch (Exception ignored) {
            }
            try {
                var nameMethod = result.getClass().getMethod("getName");
                return (String) nameMethod.invoke(result);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Map<String, Object> buildMetadata(ProceedingJoinPoint joinPoint, Object result, Audited audited) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("method", joinPoint.getSignature().toShortString());
        metadata.put("includeRequest", audited.includeRequest());
        metadata.put("includeResponse", audited.includeResponse());

        // Add parameter names and types (not values, to avoid sensitive data)
        MethodSignature sig = (MethodSignature) joinPoint.getSignature();
        String[] paramNames = sig.getParameterNames();
        Class<?>[] paramTypes = sig.getParameterTypes();
        for (int i = 0; i < paramTypes.length; i++) {
            metadata.put("param_" + (paramNames != null ? paramNames[i] : "arg" + i), paramTypes[i].getSimpleName());
        }

        return metadata;
    }
}