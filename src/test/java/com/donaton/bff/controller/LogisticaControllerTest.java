package com.donaton.bff.controller;

import com.donaton.bff.config.SecurityConfig;
import com.donaton.bff.service.LogisticaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LogisticaController.class)
@Import(SecurityConfig.class)
public class LogisticaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LogisticaService logisticaService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void configurarJwt() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("sub", "usuario-prueba")
                .claim("cognito:groups", List.of("Admin"))
                .build();

        when(jwtDecoder.decode("test-token")).thenReturn(jwt);

        when(jwtDecoder.decode("invalid-token"))
                .thenThrow(new BadJwtException("Token invalido"));
    }

    @Test
    void cuandoGetEnvios_entoncesRetornaStatus200() throws Exception {
        when(logisticaService.obtenerEnvios()).thenReturn(List.of());

        mockMvc.perform(get("/api/bff/logistica/envios")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk());
    }

    @Test
    void cuandoCrearEnvio_entoncesRetornaStatus200() throws Exception {
        Map<String, Object> body = Map.of("item", "medicamento");

        when(logisticaService.crearEnvio(anyMap()))
                .thenReturn(Map.of("id", 1));

        mockMvc.perform(post("/api/bff/logistica/envios")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk());
    }

    @Test
    void cuandoActualizarEstado_entoncesRetornaStatus200() throws Exception {
        Map<String, String> body = Map.of("estado", "EN_CAMINO");

        when(logisticaService.actualizarEstado(anyLong(), anyString()))
                .thenReturn(Map.of("mensaje", "Actualizado"));

        mockMvc.perform(patch("/api/bff/logistica/envios/1/estado")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk());
    }

    @Test
    void cuandoNoHayToken_entoncesRetorna401() throws Exception {
        mockMvc.perform(get("/api/bff/logistica/envios"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cuandoTokenEsInvalido_entoncesRetorna401() throws Exception {
        mockMvc.perform(get("/api/bff/logistica/envios")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }
}
