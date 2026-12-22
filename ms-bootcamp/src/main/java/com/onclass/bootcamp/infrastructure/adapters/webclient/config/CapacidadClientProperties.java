package com.onclass.bootcamp.infrastructure.adapters.webclient.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("services.capacidad")
public record CapacidadClientProperties(@NotBlank String url, @NotNull Duration timeout,
                                        @NotNull Duration timeoutEliminacion) {
}
