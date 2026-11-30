package com.donaton.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient donacionesClient(
            @Value("${donaton.ms.donaciones.url}") String url) {
        return WebClient.builder()
                .baseUrl(url)
                .build();
    }

    @Bean
    public WebClient logisticaClient(
            @Value("${donaton.ms.logistica.url}") String url) {
        return WebClient.builder()
                .baseUrl(url)
                .build();
    }

    @Bean
    public WebClient necesidadesClient(
            @Value("${donaton.ms.necesidades.url}") String url) {
        return WebClient.builder()
                .baseUrl(url)
                .build();
    }
}
