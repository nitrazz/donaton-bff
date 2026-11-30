package com.donaton.bff.controller;

import com.donaton.bff.config.SecurityConfig;
import com.donaton.bff.service.AdminHttpService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.*;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({
        RabbitAdminController.class,
        KafkaAdminController.class
})
@Import(SecurityConfig.class)
class AdminControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AdminHttpService adminService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    record Caso(
            boolean rabbit,
            HttpMethod metodo,
            String ruta,
            String destino,
            String json,
            int estado,
            Object... variables) {

        String frontend() {
            return "/api/bff/admin/"
                    + (rabbit ? "rabbitmq" : "kafka")
                    + ruta;
        }
    }

    @BeforeEach
    void configurarTokens() {

        Jwt admin = Jwt.withTokenValue("admin-token")
                .header("alg", "RS256")
                .claim("sub", "admin-prueba")
                .claim("cognito:groups", List.of("Admin"))
                .build();

        Jwt usuario = Jwt.withTokenValue("user-token")
                .header("alg", "RS256")
                .claim("sub", "usuario-prueba")
                .claim("cognito:groups", List.of("User"))
                .build();

        when(jwtDecoder.decode("admin-token"))
                .thenReturn(admin);

        when(jwtDecoder.decode("user-token"))
                .thenReturn(usuario);

        when(jwtDecoder.decode("invalid-token"))
                .thenThrow(new BadJwtException("Token invalido"));
    }

    static Stream<Caso> operaciones() {

        String cola = "ep5.cola.demo";
        String exchange = "ep5.exchange.demo";
        String topic = "ep5.topic.demo";

        return Stream.of(

            new Caso(true, HttpMethod.GET,
                    "/status", "/status", null, 200),

            new Caso(true, HttpMethod.GET,
                    "/queues", "/queues", null, 200),

            new Caso(true, HttpMethod.POST,
                    "/queues", "/queues",
                    "{\"name\":\"ep5.cola.demo\",\"durable\":true,\"autoDelete\":false}", 201),

            new Caso(true, HttpMethod.DELETE,
                    "/queues/" + cola, "/queues/{nombre}",
                    null, 204, cola),

            new Caso(true, HttpMethod.GET,
                    "/exchanges", "/exchanges", null, 200),

            new Caso(true, HttpMethod.POST,
                    "/exchanges", "/exchanges",
                    "{\"name\":\"ep5.exchange.demo\",\"type\":\"direct\",\"durable\":true}", 201),

            new Caso(true, HttpMethod.DELETE,
                    "/exchanges/" + exchange,
                    "/exchanges/{nombre}", null, 204, exchange),

            new Caso(true, HttpMethod.GET,
                    "/bindings", "/bindings", null, 200),

            new Caso(true, HttpMethod.POST,
                    "/bindings", "/bindings",
                    "{\"exchange\":\"ep5.exchange.demo\",\"queue\":\"ep5.cola.demo\",\"routingKey\":\"demo\"}", 201),

            new Caso(true, HttpMethod.DELETE,
                    "/bindings?exchange=" + exchange
                            + "&queue=" + cola
                            + "&propertiesKey=demo",
                    "/bindings?exchange={exchange}&queue={queue}&propertiesKey={key}",
                    null, 204, exchange, cola, "demo"),

            new Caso(false, HttpMethod.GET,
                    "/topics", "/topics", null, 200),

            new Caso(false, HttpMethod.GET,
                    "/topics/" + topic, "/topics/{nombre}",
                    null, 200, topic),

            new Caso(false, HttpMethod.POST,
                    "/topics", "/topics",
                    "{\"name\":\"ep5.topic.demo\",\"partitions\":3,\"replicationFactor\":3,\"retentionMs\":3600000}", 201),

            new Caso(false, HttpMethod.PATCH,
                    "/topics/" + topic + "/config",
                    "/topics/{nombre}/config",
                    "{\"retentionMs\":7200000}", 204, topic),

            new Caso(false, HttpMethod.PATCH,
                    "/topics/" + topic + "/partitions",
                    "/topics/{nombre}/partitions",
                    "{\"partitions\":6}", 204, topic),

            new Caso(false, HttpMethod.DELETE,
                    "/topics/" + topic, "/topics/{nombre}",
                    null, 204, topic),

            new Caso(false, HttpMethod.GET,
                    "/groups", "/groups", null, 200),

            new Caso(false, HttpMethod.GET,
                    "/groups/donaton-ms-donaciones",
                    "/groups/{groupId}",
                    null, 200, "donaton-ms-donaciones")
        );
    }

    private MockHttpServletRequestBuilder solicitud(
            Caso caso, String token) {

        MockHttpServletRequestBuilder request =
                request(caso.metodo(), caso.frontend())
                        .header("Authorization", "Bearer " + token);

        if (caso.json() != null) {
            request.contentType(MediaType.APPLICATION_JSON)
                    .content(caso.json());
        }

        return request;
    }

    @ParameterizedTest
    @MethodSource("operaciones")
    void administradorPuedeAcceder(Caso caso) throws Exception {

        Map<String, Object> body = caso.json() == null
                ? null
                : objectMapper.readValue(
                        caso.json(),
                        new TypeReference<Map<String, Object>>() {});

        ResponseEntity<String> respuesta;

        if (caso.estado() == 204) {
            respuesta = ResponseEntity.noContent().build();
        } else {
            respuesta = ResponseEntity.status(caso.estado())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("{\"resultado\":\"OK\"}");
        }

        if (caso.rabbit()) {
            when(adminService.rabbit(
                    caso.metodo(), caso.destino(),
                    body, caso.variables()))
                    .thenReturn(respuesta);
        } else {
            when(adminService.kafka(
                    caso.metodo(), caso.destino(),
                    body, caso.variables()))
                    .thenReturn(respuesta);
        }

        mockMvc.perform(solicitud(caso, "admin-token"))
                .andExpect(status().is(caso.estado()));

        if (caso.rabbit()) {
            verify(adminService).rabbit(
                    caso.metodo(), caso.destino(),
                    body, caso.variables());
        } else {
            verify(adminService).kafka(
                    caso.metodo(), caso.destino(),
                    body, caso.variables());
        }
    }

    @ParameterizedTest
    @MethodSource("operaciones")
    void usuarioNormalEsRechazado(Caso caso) throws Exception {

        mockMvc.perform(solicitud(caso, "user-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/bff/admin/rabbitmq/queues",
            "/api/bff/admin/kafka/topics"
    })
    void sinTokenEsRechazado(String ruta) throws Exception {

        mockMvc.perform(get(ruta))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(adminService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/bff/admin/rabbitmq/queues",
            "/api/bff/admin/kafka/topics"
    })
    void tokenInvalidoEsRechazado(String ruta) throws Exception {

        mockMvc.perform(get(ruta)
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(adminService);
    }
}
