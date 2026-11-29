package com.example.redNorte.kafkaadmin.controller;

import com.example.redNorte.kafkaadmin.dto.ParticionesRequest;
import com.example.redNorte.kafkaadmin.dto.TopicoRequest;
import com.example.redNorte.kafkaadmin.dto.TopicoResponse;
import com.example.redNorte.kafkaadmin.service.TopicoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TopicoController {

    private final TopicoService service;

    public TopicoController(TopicoService service) {
        this.service = service;
    }

    @GetMapping("/topics")
    public List<String> listar() {
        return service.listar();
    }

    @GetMapping("/topics/{name}")
    public TopicoResponse obtener(@PathVariable("name") String name) {
        return service.obtener(name);
    }

    @PostMapping("/topics")
    public ResponseEntity<Void> crear(@Valid @RequestBody TopicoRequest request) {
        service.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PutMapping("/topics/{name}/partitions")
    public ResponseEntity<Void> particiones(@PathVariable("name") String name,
                                            @Valid @RequestBody ParticionesRequest request) {
        service.aumentarParticiones(name, request.total());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/topics/{name}")
    public ResponseEntity<Void> eliminar(@PathVariable("name") String name) {
        service.eliminar(name);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/brokers")
    public List<String> brokers() {
        return service.brokers();
    }
}
