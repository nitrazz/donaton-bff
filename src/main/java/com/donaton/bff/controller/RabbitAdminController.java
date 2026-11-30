package com.donaton.bff.controller;

import com.donaton.bff.service.AdminHttpService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/bff/admin/rabbitmq")
public class RabbitAdminController {

    private final AdminHttpService adminService;

    public RabbitAdminController(AdminHttpService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/status")
    public ResponseEntity<String> estado() {
        return adminService.rabbit(HttpMethod.GET, "/status", null);
    }

    @GetMapping("/queues")
    public ResponseEntity<String> listarColas() {
        return adminService.rabbit(HttpMethod.GET, "/queues", null);
    }

    @PostMapping("/queues")
    public ResponseEntity<String> crearCola(
            @RequestBody Map<String, Object> body) {
        return adminService.rabbit(HttpMethod.POST, "/queues", body);
    }

    @DeleteMapping("/queues/{nombre}")
    public ResponseEntity<String> eliminarCola(
            @PathVariable String nombre) {
        return adminService.rabbit(
                HttpMethod.DELETE, "/queues/{nombre}",
                null, validarNombre(nombre));
    }

    @GetMapping("/exchanges")
    public ResponseEntity<String> listarExchanges() {
        return adminService.rabbit(HttpMethod.GET, "/exchanges", null);
    }

    @PostMapping("/exchanges")
    public ResponseEntity<String> crearExchange(
            @RequestBody Map<String, Object> body) {
        return adminService.rabbit(HttpMethod.POST, "/exchanges", body);
    }

    @DeleteMapping("/exchanges/{nombre}")
    public ResponseEntity<String> eliminarExchange(
            @PathVariable String nombre) {
        return adminService.rabbit(
                HttpMethod.DELETE, "/exchanges/{nombre}",
                null, validarNombre(nombre));
    }

    @GetMapping("/bindings")
    public ResponseEntity<String> listarBindings() {
        return adminService.rabbit(HttpMethod.GET, "/bindings", null);
    }

    @PostMapping("/bindings")
    public ResponseEntity<String> crearBinding(
            @RequestBody Map<String, Object> body) {
        return adminService.rabbit(HttpMethod.POST, "/bindings", body);
    }

    @DeleteMapping("/bindings")
    public ResponseEntity<String> eliminarBinding(
            @RequestParam String exchange,
            @RequestParam String queue,
            @RequestParam String propertiesKey) {

        return adminService.rabbit(
                HttpMethod.DELETE,
                "/bindings?exchange={exchange}&queue={queue}&propertiesKey={key}",
                null,
                validarNombre(exchange),
                validarNombre(queue),
                propertiesKey);
    }

    private String validarNombre(String nombre) {
        if (nombre == null
                || !nombre.matches("[a-zA-Z0-9._-]{1,249}")
                || nombre.equals(".")
                || nombre.equals("..")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nombre de recurso invalido");
        }
        return nombre;
    }
}
