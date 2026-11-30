package com.donaton.bff.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CognitoJwtConfigTest {

    private static final String ISSUER =
            "https://cognito.example.test/pool";

    private static final String CLIENT_ID =
            "cliente-prueba";

    private static RSAKey clave;
    private static HttpServer servidor;
    private static JwtDecoder decoder;

    @BeforeAll
    static void preparar() throws Exception {

        clave = new RSAKeyGenerator(2048)
                .keyID("clave-prueba")
                .generate();

        byte[] jwks = new JWKSet(clave.toPublicJWK())
                .toString()
                .getBytes(StandardCharsets.UTF_8);

        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        servidor.createContext("/jwks", exchange -> {
            exchange.getResponseHeaders()
                    .set("Content-Type", "application/json");

            exchange.sendResponseHeaders(200, jwks.length);

            try (var salida = exchange.getResponseBody()) {
                salida.write(jwks);
            }
        });

        servidor.start();

        String jwksUri = "http://127.0.0.1:"
                + servidor.getAddress().getPort() + "/jwks";

        decoder = new CognitoJwtConfig()
                .jwtDecoder(ISSUER, jwksUri, CLIENT_ID);
    }

    @AfterAll
    static void cerrar() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    private JWTClaimsSet.Builder claimsValidos() {

        Instant ahora = Instant.now();

        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject("usuario-prueba")
                .issueTime(Date.from(ahora.minusSeconds(600)))
                .expirationTime(Date.from(ahora.plusSeconds(600)))
                .claim("client_id", CLIENT_ID)
                .claim("token_use", "access")
                .claim("scope", "openid email donaton-api/access")
                .claim("cognito:groups", List.of("Admin"));
    }

    private String firmar(
            JWTClaimsSet claims, RSAKey firma) throws Exception {

        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256)
                        .keyID("clave-prueba")
                        .build(),
                claims);

        jwt.sign(new RSASSASigner(firma));

        return jwt.serialize();
    }

    @Test
    void aceptaTokenValido() throws Exception {

        String token = firmar(claimsValidos().build(), clave);

        var jwt = decoder.decode(token);

        assertEquals("access", jwt.getClaimAsString("token_use"));
        assertEquals(CLIENT_ID, jwt.getClaimAsString("client_id"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "issuer",
            "client_id",
            "token_use",
            "scope",
            "missing_scope",
            "expired",
            "missing_exp",
            "missing_client",
            "missing_token_use"
    })
    void rechazaClaimsInvalidos(String caso) throws Exception {

        var claims = claimsValidos();

        switch (caso) {
            case "issuer" ->
                    claims.issuer("https://emisor-invalido.test");

            case "client_id" ->
                    claims.claim("client_id", "otro-cliente");

            case "token_use" ->
                    claims.claim("token_use", "id");

            case "scope" ->
                    claims.claim("scope", "openid email");

            case "missing_scope" ->
                    claims.claim("scope", null);

            case "expired" ->
                    claims.expirationTime(
                            Date.from(Instant.now().minusSeconds(300)));

            case "missing_exp" ->
                    claims.expirationTime(null);

            case "missing_client" ->
                    claims.claim("client_id", null);

            case "missing_token_use" ->
                    claims.claim("token_use", null);
        }

        String token = firmar(claims.build(), clave);

        assertThrows(JwtException.class,
                () -> decoder.decode(token));
    }

    @Test
    void rechazaFirmaIncorrecta() throws Exception {

        RSAKey otraClave = new RSAKeyGenerator(2048)
                .generate();

        String token = firmar(
                claimsValidos().build(), otraClave);

        assertThrows(JwtException.class,
                () -> decoder.decode(token));
    }
}
