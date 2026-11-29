package com.example.redNorte.demo.dto;

/** Contratos de los mensajes que se publican en Kafka. */
public final class KafkaEventos {

    private KafkaEventos() {
    }

    public record PedidoKafkaEvento(String eventoId, Long pedidoId, String estado, int total, String fecha) {
    }

    public record InventarioKafkaEvento(String eventoId, Long productoId, String nombre, int stock, String fecha) {
    }
}
