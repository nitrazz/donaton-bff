package com.donaton.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

@Configuration
public class CognitoJwtConfig {

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
            String issuer,

            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}")
            String jwkSetUri,

            @Value("${app.jwt.client-id}")
            String clientId) {

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
                        .jwsAlgorithm(SignatureAlgorithm.RS256)
                        .build();

        decoder.setJwtValidator(
                crearValidador(issuer, clientId));

        return decoder;
    }

    static OAuth2TokenValidator<Jwt> crearValidador(
            String issuer, String clientId) {

        return new DelegatingOAuth2TokenValidator<Jwt>(

                JwtValidators.createDefaultWithIssuer(issuer),

                new JwtClaimValidator<Instant>(
                        "exp", Objects::nonNull),

                new JwtClaimValidator<Object>(
                        "client_id", clientId::equals),

                new JwtClaimValidator<Object>(
                        "token_use", "access"::equals),

                new JwtClaimValidator<Object>(
                        "scope",
                        claim -> claim instanceof String scopes
                                && Arrays.asList(scopes.split("\\s+"))
                                        .contains("donaton-api/access"))
        );
    }
}
