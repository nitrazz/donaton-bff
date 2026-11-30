package com.donaton.bff.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;

@Service
public class AdminHttpService {

    private final RestClient rabbitClient;
    private final RestClient kafkaClient;

    private final String rabbitKey;
    private final String kafkaKey;

    public AdminHttpService(
            @Value("${donaton-admin.rabbitmq.url}") String rabbitUrl,
            @Value("${donaton-admin.rabbitmq.api-key}") String rabbitKey,
            @Value("${donaton-admin.kafka.url}") String kafkaUrl,
            @Value("${donaton-admin.kafka.api-key}") String kafkaKey) {

        this.rabbitClient = crearCliente(rabbitUrl);
        this.kafkaClient = crearCliente(kafkaUrl);
        this.rabbitKey = rabbitKey;
        this.kafkaKey = kafkaKey;
    }

    private RestClient crearCliente(String url) {

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        JdkClientHttpRequestFactory factory =
                new JdkClientHttpRequestFactory(httpClient);

        factory.setReadTimeout(Duration.ofSeconds(20));

        return RestClient.builder()
                .baseUrl(url)
                .requestFactory(factory)
                .build();
    }

    public ResponseEntity<String> rabbit(
            HttpMethod method, String path,
            Object body, Object... variables) {

        return enviar(
                rabbitClient,
                rabbitKey,
                method,
                "/api/v1/admin/rabbitmq" + path,
                body,
                variables
        );
    }

    public ResponseEntity<String> kafka(
            HttpMethod method, String path,
            Object body, Object... variables) {

        return enviar(
                kafkaClient,
                kafkaKey,
                method,
                "/api/v1/admin/kafka" + path,
                body,
                variables
        );
    }

    private ResponseEntity<String> enviar(
            RestClient client,
            String apiKey,
            HttpMethod method,
            String path,
            Object body,
            Object... variables) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Servicio administrativo no configurado"
            );
        }

        try {
            RestClient.RequestBodySpec request = client
                    .method(method)
                    .uri(path, variables)
                    .header("X-Admin-Key", apiKey)
                    .accept(MediaType.APPLICATION_JSON);

            if (body != null) {
                request.contentType(MediaType.APPLICATION_JSON)
                        .body(body);
            }

            ResponseEntity<String> response =
                    request.retrieve().toEntity(String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Respuesta administrativa inesperada"
                );
            }

            if (response.getBody() == null) {
                return ResponseEntity
                        .status(response.getStatusCode())
                        .build();
            }

            return ResponseEntity
                    .status(response.getStatusCode())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(response.getBody());

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            HttpStatusCode codigo = switch (status) {
                case 400, 403, 404, 409, 412, 422, 429, 503, 504 ->
                        HttpStatusCode.valueOf(status);
                default -> HttpStatus.BAD_GATEWAY;
            };

            throw new ResponseStatusException(
                    codigo,
                    "Operacion administrativa rechazada"
            );

        } catch (ResourceAccessException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Servicio administrativo no disponible"
            );

        } catch (RestClientException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Error de comunicacion administrativa"
            );
        }
    }
}
