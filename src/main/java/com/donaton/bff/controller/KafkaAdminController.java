package com.donaton.bff.controller;

import com.donaton.bff.service.AdminHttpService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/bff/admin/kafka")
public class KafkaAdminController {

    private final AdminHttpService adminService;

    public KafkaAdminController(AdminHttpService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/topics")
    public ResponseEntity<String> listarTopics() {
        return adminService.kafka(HttpMethod.GET, "/topics", null);
    }

    @GetMapping("/topics/{nombre}")
    public ResponseEntity<String> consultarTopic(
            @PathVariable String nombre) {

        return adminService.kafka(
                HttpMethod.GET, "/topics/{nombre}",
                null, validarNombre(nombre));
    }

    @PostMapping("/topics")
    public ResponseEntity<String> crearTopic(
            @RequestBody Map<String, Object> body) {

        return adminService.kafka(
                HttpMethod.POST, "/topics", body);
    }

    @PatchMapping("/topics/{nombre}/config")
    public ResponseEntity<String> actualizarConfiguracion(
            @PathVariable String nombre,
            @RequestBody Map<String, Object> body) {

        return adminService.kafka(
                HttpMethod.PATCH,
                "/topics/{nombre}/config",
                body, validarNombre(nombre));
    }

    @PatchMapping("/topics/{nombre}/partitions")
    public ResponseEntity<String> aumentarParticiones(
            @PathVariable String nombre,
            @RequestBody Map<String, Object> body) {

        return adminService.kafka(
                HttpMethod.PATCH,
                "/topics/{nombre}/partitions",
                body, validarNombre(nombre));
    }

    @DeleteMapping("/topics/{nombre}")
    public ResponseEntity<String> eliminarTopic(
            @PathVariable String nombre) {

        return adminService.kafka(
                HttpMethod.DELETE, "/topics/{nombre}",
                null, validarNombre(nombre));
    }

    @GetMapping("/groups")
    public ResponseEntity<String> listarGrupos() {
        return adminService.kafka(HttpMethod.GET, "/groups", null);
    }

    @GetMapping("/groups/{groupId}")
    public ResponseEntity<String> consultarGrupo(
            @PathVariable String groupId) {

        return adminService.kafka(
                HttpMethod.GET, "/groups/{groupId}",
                null, validarNombre(groupId));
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
