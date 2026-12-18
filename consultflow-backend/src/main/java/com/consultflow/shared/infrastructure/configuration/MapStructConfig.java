package com.consultflow.shared.infrastructure.configuration;

import org.mapstruct.Mapper;
import org.springframework.context.annotation.Configuration;

/**
 * MapStruct configuration for the application.
 * <p>
 * This configuration class enables Spring component model for MapStruct mappers,
 * allowing them to be injected as Spring beans and use other Spring beans.
 */
@Configuration
public class MapStructConfig {
    // MapStruct configuration is primarily done via annotation processor options
    // in maven-compiler-plugin. This class exists as a placeholder for any
    // future Spring-specific MapStruct configuration.
}