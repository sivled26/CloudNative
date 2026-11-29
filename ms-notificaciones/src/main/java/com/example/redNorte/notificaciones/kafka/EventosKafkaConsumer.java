package com.example.redNorte.notificaciones.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Consumidores. Cada groupId recibe todos los eventos de forma independiente. */
@Component
public class EventosKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventosKafkaConsumer.class);
    private static final int UMBRAL_STOCK_BAJO = 5;

    private final JsonMapper json;

    public EventosKafkaConsumer(JsonMapper json) {
        this.json = json;
    }

    @KafkaListener(topics = "pedidos.eventos", groupId = "notificaciones-pedidos", concurrency = "3")
    public void notificar(ConsumerRecord<String, String> record) {
        PedidoKafkaEvento evento = leerPedido(record);
        log.info("[notificaciones] pedido={} estado={} particion={} offset={}",
                evento.pedidoId(), evento.estado(), record.partition(), record.offset());
    }

    @KafkaListener(topics = "pedidos.eventos", groupId = "auditoria-pedidos")
    public void auditar(ConsumerRecord<String, String> record) {
        PedidoKafkaEvento evento = leerPedido(record);
        log.info("[auditoria] pedido={} estado={} total={} fecha={}",
                evento.pedidoId(), evento.estado(), evento.total(), evento.fecha());
    }

    @KafkaListener(topics = "inventario.eventos", groupId = "inventario-alertas", concurrency = "2")
    public void revisarStock(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            log.info("[inventario] producto={} eliminado", record.key());
            return;
        }
        InventarioKafkaEvento evento = json.readValue(record.value(), InventarioKafkaEvento.class);
        if (evento.productoId() == null || evento.stock() == null) {
            throw new EventoInvalidoException("Evento de inventario sin productoId o stock");
        }
        if (evento.stock() <= UMBRAL_STOCK_BAJO) {
            log.warn("[inventario] STOCK BAJO {}: quedan {}", evento.nombre(), evento.stock());
        } else {
            log.info("[inventario] {}: stock {}", evento.nombre(), evento.stock());
        }
    }

    /** Solo registra lo que cayo en las DLT. */
    @KafkaListener(topics = {"pedidos.eventos.DLT", "inventario.eventos.DLT"}, groupId = "dlt-monitor")
    public void dlt(ConsumerRecord<String, String> record) {
        log.error("[DLT] topico={} particion={} offset={} valor={}",
                record.topic(), record.partition(), record.offset(), record.value());
    }

    private PedidoKafkaEvento leerPedido(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            throw new EventoInvalidoException("Evento de pedido vacio");
        }
        PedidoKafkaEvento evento = json.readValue(record.value(), PedidoKafkaEvento.class);
        if (evento.pedidoId() == null || evento.estado() == null) {
            throw new EventoInvalidoException("Evento de pedido sin pedidoId o estado");
        }
        return evento;
    }
}
