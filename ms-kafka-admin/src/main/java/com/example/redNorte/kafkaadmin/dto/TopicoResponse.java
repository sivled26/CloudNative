package com.example.redNorte.kafkaadmin.dto;

import java.util.List;
import java.util.Map;

public record TopicoResponse(String nombre, List<Particion> particiones, Map<String, String> configuracion) {

    public record Particion(int id, Integer lider, List<Integer> replicas, List<Integer> isr) {
    }
}
