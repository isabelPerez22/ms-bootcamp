package com.onclass.bootcamp.application.config;

import com.onclass.bootcamp.infrastructure.adapters.webclient.config.CapacidadClientProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/** El WebClient de ms-reporte ({@code services.reporte.url}) se agregará con su historia de usuario. */
@Configuration
@EnableConfigurationProperties(CapacidadClientProperties.class)
public class WebClientConfig {

    @Bean
    public WebClient capacidadWebClient(WebClient.Builder webClientBuilder, CapacidadClientProperties properties) {
        return webClientBuilder.baseUrl(properties.url()).build();
    }
}
