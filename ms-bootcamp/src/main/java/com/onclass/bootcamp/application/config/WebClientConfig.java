package com.onclass.bootcamp.application.config;

import com.onclass.bootcamp.infrastructure.adapters.webclient.config.CapacidadClientProperties;
import com.onclass.bootcamp.infrastructure.adapters.webclient.config.ReporteClientProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties({CapacidadClientProperties.class, ReporteClientProperties.class})
public class WebClientConfig {

    @Bean
    public WebClient capacidadWebClient(WebClient.Builder webClientBuilder, CapacidadClientProperties properties) {
        return webClientBuilder.baseUrl(properties.url()).build();
    }

    @Bean
    public WebClient reporteWebClient(WebClient.Builder webClientBuilder, ReporteClientProperties properties) {
        return webClientBuilder.baseUrl(properties.url()).build();
    }
}
