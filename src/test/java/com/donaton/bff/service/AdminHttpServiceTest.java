package com.donaton.bff.service;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AdminHttpServiceTest {

    private HttpServer server;

    private final AtomicReference<String> metodo =
            new AtomicReference<>();

    private final AtomicReference<String> ruta =
            new AtomicReference<>();

    private final AtomicReference<String> clave =
            new AtomicReference<>();

    private final AtomicReference<String> cuerpo =
            new AtomicReference<>();

    private final AtomicInteger solicitudes =
            new AtomicInteger();

    private String iniciarServidor(
            int status, String respuesta) throws Exception {

        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/", exchange -> {

            solicitudes.incrementAndGet();

            metodo.set(exchange.getRequestMethod());
            ruta.set(exchange.getRequestURI().toString());
            clave.set(exchange.getRequestHeaders()
                    .getFirst("X-Admin-Key"));

            cuerpo.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8));

            if (status == 302) {
                exchange.getResponseHeaders()
                        .set("Location", "/redireccion");
            }

            exchange.getResponseHeaders()
                    .set("Content-Type", "application/json");

            if (status == 204) {
                exchange.sendResponseHeaders(status, -1);
            } else {
                byte[] bytes = respuesta.getBytes(
                        StandardCharsets.UTF_8);

                exchange.sendResponseHeaders(
                        status, bytes.length);

                exchange.getResponseBody().write(bytes);
            }

            exchange.close();
        });

        server.start();

        return "http://127.0.0.1:"
                + server.getAddress().getPort();
    }

    private AdminHttpService servicio(String url) {
        return new AdminHttpService(
                url, "rabbit-test-key",
                url, "kafka-test-key");
    }

    @AfterEach
    void cerrarServidor() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void rabbitEnviaClaveYRutaCorrectas() throws Exception {

        String url = iniciarServidor(200, "[]");

        var respuesta = servicio(url)
                .rabbit(HttpMethod.GET, "/queues", null);

        assertEquals(200, respuesta.getStatusCode().value());
        assertEquals("[]", respuesta.getBody());
        assertEquals("GET", metodo.get());
        assertEquals("rabbit-test-key", clave.get());

        assertEquals(
                "/api/v1/admin/rabbitmq/queues",
                ruta.get());
    }

    @Test
    void kafkaEnviaPatchYClaveCorrecta() throws Exception {

        String url = iniciarServidor(204, "");

        var respuesta = servicio(url).kafka(
                HttpMethod.PATCH,
                "/topics/{nombre}/config",
                Map.of("retentionMs", 7200000),
                "ep5.topic.demo");

        assertEquals(204, respuesta.getStatusCode().value());
        assertNull(respuesta.getBody());

        assertEquals("PATCH", metodo.get());
        assertEquals("kafka-test-key", clave.get());

        assertEquals(
                "/api/v1/admin/kafka/topics/ep5.topic.demo/config",
                ruta.get());

        assertTrue(cuerpo.get().contains("7200000"));
    }

    @Test
    void eliminarColaConservaCodigo204() throws Exception {

        String url = iniciarServidor(204, "");

        var respuesta = servicio(url).rabbit(
                HttpMethod.DELETE,
                "/queues/{nombre}",
                null, "ep5.cola.demo");

        assertEquals(204, respuesta.getStatusCode().value());
        assertNull(respuesta.getBody());
        assertEquals("DELETE", metodo.get());

        assertEquals(
                "/api/v1/admin/rabbitmq/queues/ep5.cola.demo",
                ruta.get());
    }

    @Test
    void parametrosDeBindingSeCodifican() throws Exception {

        String url = iniciarServidor(204, "");

        servicio(url).rabbit(
                HttpMethod.DELETE,
                "/bindings?exchange={exchange}&queue={queue}&propertiesKey={key}",
                null,
                "ep5.exchange.demo",
                "ep5.cola.demo",
                "a&b=c");

        assertTrue(ruta.get().contains(
                "propertiesKey=a%26b%3Dc"));
    }

    @Test
    void sinClaveNoEnviaSolicitud() throws Exception {

        String url = iniciarServidor(200, "[]");

        var cliente = new AdminHttpService(
                url, "", url, "");

        var error = assertThrows(
                ResponseStatusException.class,
                () -> cliente.rabbit(
                        HttpMethod.GET, "/queues", null));

        assertEquals(503, error.getStatusCode().value());
        assertEquals(0, solicitudes.get());
    }

    @ParameterizedTest
    @CsvSource({
            "400,400",
            "409,409",
            "401,502",
            "500,502"
    })
    void controlaErroresHttp(
            int recibido, int esperado) throws Exception {

        String url = iniciarServidor(
                recibido, "{\"error\":\"detalle interno\"}");

        var error = assertThrows(
                ResponseStatusException.class,
                () -> servicio(url).kafka(
                        HttpMethod.GET, "/topics", null));

        assertEquals(
                esperado, error.getStatusCode().value());

        assertFalse(error.getMessage()
                .contains("detalle interno"));
    }

    @Test
    void noSigueRedirecciones() throws Exception {

        String url = iniciarServidor(302, "");

        var error = assertThrows(
                ResponseStatusException.class,
                () -> servicio(url).rabbit(
                        HttpMethod.GET, "/queues", null));

        assertEquals(502, error.getStatusCode().value());
        assertEquals(1, solicitudes.get());
    }
}
