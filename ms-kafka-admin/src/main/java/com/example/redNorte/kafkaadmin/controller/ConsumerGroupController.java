package com.example.redNorte.kafkaadmin.controller;

import com.example.redNorte.kafkaadmin.dto.GrupoResponse;
import com.example.redNorte.kafkaadmin.dto.ResetOffsetsRequest;
import com.example.redNorte.kafkaadmin.service.ConsumerGroupService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET    /groups                        lista los consumer groups
 * GET    /groups/{id}                   miembros, particiones asignadas, offsets y lag
 * POST   /groups/{id}/reset-offsets     mueve offsets a earliest/latest (grupo sin consumidores)
 * DELETE /groups/{id}                   elimina un grupo vacio
 */
@RestController
public class ConsumerGroupController {

    private final ConsumerGroupService service;

    public ConsumerGroupController(ConsumerGroupService service) {
        this.service = service;
    }

    @GetMapping("/groups")
    public List<String> listar() {
        return service.listar();
    }

    @GetMapping("/groups/{id}")
    public GrupoResponse obtener(@PathVariable("id") String id) {
        return service.obtener(id);
    }

    @PostMapping("/groups/{id}/reset-offsets")
    public ResponseEntity<Void> reiniciar(@PathVariable("id") String id,
                                          @Valid @RequestBody ResetOffsetsRequest request) {
        service.reiniciarOffsets(id, request.topico(), request.posicion());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/groups/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") String id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
