package com.consultflow.shared.domain.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Annotation marking a class as an application service.
 * <p>
 * Application services orchestrate use cases by coordinating domain objects,
 * managing transactions, and publishing domain events.
 * They are the entry points for external requests (REST controllers, message consumers).
 * <p>
 * This annotation combines {@link Service} for Spring bean registration,
 * {@link Transactional} for transaction management, and a semantic marker
 * for architecture testing and documentation.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Service
@Transactional
public @interface ApplicationService {

    /**
     * The bean name for this application service.
     * If not specified, Spring will generate one from the class name.
     *
     * @return the bean name
     */
    String value() default "";
}