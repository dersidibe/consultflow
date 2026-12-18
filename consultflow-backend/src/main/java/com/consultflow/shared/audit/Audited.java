package com.consultflow.shared.audit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to mark methods for automatic audit logging.
 * <p>
 * When applied to a method, the {@link AuditAspect} will create an audit log entry
 * capturing the actor, action, resource type, and outcome.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {

    /**
     * The action being performed (e.g., "CREATE", "UPDATE", "DELETE", "EXPORT", "LOGIN").
     *
     * @return the action name
     */
    String action();

    /**
     * The type of resource being acted upon (e.g., "PROJECT", "CLIENT", "INVOICE", "USER").
     *
     * @return the resource type
     */
    String resourceType();

    /**
     * Whether to include request parameters in audit metadata (excluding sensitive data).
     *
     * @return true to include request info
     */
    boolean includeRequest() default true;

    /**
     * Whether to include response data in audit metadata (excluding sensitive data).
     *
     * @return true to include response info
     */
    boolean includeResponse() default false;
}