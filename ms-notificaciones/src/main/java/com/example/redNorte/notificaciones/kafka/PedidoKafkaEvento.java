package com.example.redNorte.notificaciones.kafka;

public record PedidoKafkaEvento(String eventoId, Long pedidoId, String estado, Integer total, String fecha) {
}
