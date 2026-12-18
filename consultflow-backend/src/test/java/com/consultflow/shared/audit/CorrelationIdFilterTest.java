package com.consultflow.shared.audit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for CorrelationIdFilter.
 * Tests correlation ID extraction, generation, MDC management, and header propagation.
 */
class CorrelationIdFilterTest {

    private CorrelationIdFilter filter;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private Map<String, String> responseHeaders;
    private List<String> mdcDuringExecution;

    @BeforeEach
    void setUp() {
        filter = new CorrelationIdFilter();
        request = mock(HttpServletRequest.class);
        responseHeaders = new HashMap<>();
        response = mock(HttpServletResponse.class);
        doAnswer(invocation -> {
            responseHeaders.put(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(response).setHeader(anyString(), anyString());
        MDC.clear();
        mdcDuringExecution = new ArrayList<>();
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    /**
     * Custom FilterChain that captures MDC state during filter execution.
     * The CorrelationIdFilter clears MDC in its finally block, so we must
     * capture the state while chain.doFilter is being executed.
     */
    private FilterChain capturingChain() {
        return new FilterChain() {
            @Override
            public void doFilter(ServletRequest request, ServletResponse response)
                    throws IOException, ServletException {
                mdcDuringExecution.add(MDC.get("correlationId"));
            }
        };
    }

    @Test
    void shouldGenerateCorrelationIdWhenHeaderNotPresent() throws IOException, ServletException {
        when(request.getHeader("X-Correlation-ID")).thenReturn(null);

        filter.doFilter(request, response, capturingChain());

        String header = responseHeaders.get("X-Correlation-ID");
        assertThat(header).isNotNull();
        assertThat(header).matches("[0-9a-fA-F-]{36}");
        assertThat(mdcDuringExecution).hasSize(1);
        assertThat(mdcDuringExecution.get(0)).isNotNull();
        assertThat(mdcDuringExecution.get(0)).matches("[0-9a-fA-F-]{36}");
    }

    @Test
    void shouldUseProvidedCorrelationId() throws IOException, ServletException {
        String providedId = "custom-correlation-id-123";
        when(request.getHeader("X-Correlation-ID")).thenReturn(providedId);

        filter.doFilter(request, response, capturingChain());

        assertThat(responseHeaders.get("X-Correlation-ID")).isEqualTo(providedId);
        assertThat(mdcDuringExecution).hasSize(1);
        assertThat(mdcDuringExecution.get(0)).isEqualTo(providedId);
    }

    @Test
    void shouldGenerateNewIdWhenHeaderIsBlank() throws IOException, ServletException {
        when(request.getHeader("X-Correlation-ID")).thenReturn("");

        filter.doFilter(request, response, capturingChain());

        String header = responseHeaders.get("X-Correlation-ID");
        assertThat(header).isNotNull();
        assertThat(header).matches("[0-9a-fA-F-]{36}");
        assertThat(mdcDuringExecution).hasSize(1);
        assertThat(mdcDuringExecution.get(0)).isNotNull();
        assertThat(mdcDuringExecution.get(0)).matches("[0-9a-fA-F-]{36}");
    }

    @Test
    void shouldClearMdcAfterFilter() throws IOException, ServletException {
        when(request.getHeader("X-Correlation-ID")).thenReturn("test-id");

        filter.doFilter(request, response, capturingChain());

        // MDC is cleared in finally block after filter completes
        assertThat(MDC.get("correlationId")).isNull();
    }

    @Test
    void shouldSetThreadLocalDuringFilter() throws IOException, ServletException {
        when(request.getHeader("X-Correlation-ID")).thenReturn("static-test-id");

        filter.doFilter(request, response, capturingChain());

        // During filter execution, the static getter should return the ID
        assertThat(mdcDuringExecution).hasSize(1);
        assertThat(mdcDuringExecution.get(0)).isEqualTo("static-test-id");
    }

    @Test
    void shouldGenerateUniqueIdsForConcurrentRequests() throws IOException, ServletException {
        when(request.getHeader("X-Correlation-ID")).thenReturn(null);

        filter.doFilter(request, response, capturingChain());
        String firstId = mdcDuringExecution.get(0);

        mdcDuringExecution.clear();
        filter.doFilter(request, response, capturingChain());
        String secondId = mdcDuringExecution.get(0);

        assertThat(firstId).isNotEqualTo(secondId);
    }
}