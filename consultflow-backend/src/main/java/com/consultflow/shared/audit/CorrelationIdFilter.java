package com.consultflow.shared.audit;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * Servlet filter that manages correlation IDs for request tracing.
 * <p>
 * Extracts the correlation ID from the {@code X-Correlation-ID} header
 * or generates a new one if not present. Adds the correlation ID to the
 * SLF4J MDC for automatic inclusion in all log statements, and returns
 * it in the response header for client-side tracing.
 * <p>
 * Order: Runs very early (before security filters) to ensure correlation
 * ID is available for all subsequent processing.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class CorrelationIdFilter implements Filter {

    public static final String HEADER_NAME = "X-Correlation-ID";
    private static final ThreadLocal<String> CORRELATION_ID = new ThreadLocal<>();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String correlationId = httpRequest.getHeader(HEADER_NAME);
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

    /**
     * Returns the current correlation ID for the executing thread.
     *
     * @return the correlation ID, or null if not set
     */
    public static String getCorrelationId() {
        return CORRELATION_ID.get();
    }
}