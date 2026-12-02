package com.donaton.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${app.cors.allowed-origins:http://localhost:5173}")
    private String allowedOrigin;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, @Value("${app.jwt.roles-claim:cognito:groups}") String rolesClaim) throws Exception {
        // Integra nuestro conversor de roles para entender las solicitudes de Cognito
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(new JwtRoleConverter(rolesClaim));

        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Rutas que requieran verificación con Rol de Admin
                        .requestMatchers("/api/bff/admin", "/api/bff/admin/**").hasRole("Admin")
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/bff/necesidades").authenticated()
                        .requestMatchers("/api/bff/necesidades", "/api/bff/necesidades/**").hasRole("Admin")
                        .requestMatchers(org.springframework.http.HttpMethod.PATCH, "/api/bff/donaciones/*/completar").hasRole("Admin")
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/bff/logistica/envios").hasRole("Admin")
                        .requestMatchers(org.springframework.http.HttpMethod.PATCH, "/api/bff/logistica/envios/*/estado").hasRole("Admin")
                        // Permite el resto de peticiones que contengan un token válido
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(
            java.util.Arrays.stream(allowedOrigin.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList()
        );
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
