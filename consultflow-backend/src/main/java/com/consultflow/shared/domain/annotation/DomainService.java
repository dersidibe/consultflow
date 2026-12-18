package com.consultflow.shared.domain.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.stereotype.Component;

/**
 * Annotation marking a class as a domain service.
 * <p>
 * Domain services are stateless operations that don't naturally fit within a single aggregate.
 * They encapsulate domain logic that spans multiple aggregates or involves external dependencies.
 * <p>
 * This annotation combines {@link Component} for Spring bean registration with a semantic
 * marker for architecture testing and documentation.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
public @interface DomainService {

    /**
     * The bean name for this domain service.
     * If not specified, Spring will generate one from the class name.
     *
     * @return the bean name
     */
    String value() default "";
}