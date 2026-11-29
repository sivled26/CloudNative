package com.example.redNorte.notificaciones.kafka;

public record InventarioKafkaEvento(String eventoId, Long productoId, String nombre, Integer stock, String fecha) {
}
