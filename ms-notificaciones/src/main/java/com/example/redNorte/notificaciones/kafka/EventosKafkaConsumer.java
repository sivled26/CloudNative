package com.example.redNorte.notificaciones.kafka;

import com.example.redNorte.notificaciones.kafka.servicio.InventarioService;
import com.example.redNorte.notificaciones.kafka.servicio.PedidoEventoService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Capa de mensajeria: recibe de Kafka, convierte el JSON al DTO, lo valida y delega
 * en los servicios de negocio. Los errores los maneja KafkaErrorConfig (reintentos + DLT).
 *
 * Consumer groups:
 *  notificaciones-pedidos  3 hilos = 3 particiones de pedidos.eventos (reparten la carga)
 *  auditoria-pedidos       grupo aparte: recibe TODOS los eventos de nuevo, sin competir
 *  inventario-alertas      2 hilos = 2 particiones de inventario.eventos
 *  dlt-monitor             registra lo que llego a las DLT
 * Si se levantan mas instancias del servicio, Kafka reparte las particiones entre ellas.
 */
@Component
public class EventosKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventosKafkaConsumer.class);

    private final JsonMapper json;
    private final PedidoEventoService pedidos;
    private final InventarioService inventario;

    public EventosKafkaConsumer(JsonMapper json, PedidoEventoService pedidos, InventarioService inventario) {
        this.json = json;
        this.pedidos = pedidos;
        this.inventario = inventario;
    }

    @KafkaListener(id = "notificaciones-pedidos", topics = "${app.kafka.topics.pedidos}",
            groupId = "notificaciones-pedidos", concurrency = "3")
    public void notificar(ConsumerRecord<String, String> record) {
        log.debug("Recibido {}-{}@{}", record.topic(), record.partition(), record.offset());
        pedidos.notificarCliente(leerPedido(record));
    }

    @KafkaListener(id = "auditoria-pedidos", topics = "${app.kafka.topics.pedidos}",
            groupId = "auditoria-pedidos")
    public void auditar(ConsumerRecord<String, String> record) {
        pedidos.auditar(leerPedido(record));
    }

    @KafkaListener(id = "inventario-alertas", topics = "${app.kafka.topics.inventario}",
            groupId = "inventario-alertas", concurrency = "2")
    public void revisarStock(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            // tombstone: el producto fue eliminado (la compactacion borrara la clave)
            inventario.productoEliminado(record.key());
            return;
        }
        InventarioKafkaEvento evento = json.readValue(record.value(), InventarioKafkaEvento.class);
        if (evento.productoId() == null || evento.stock() == null) {
            throw new EventoInvalidoException("Evento de inventario sin productoId o stock: " + record.value());
        }
        inventario.revisarStock(evento);
    }

    /** Solo registra lo que cayo en las DLT, con la causa que agrega DeadLetterPublishingRecoverer. */
    @KafkaListener(id = "dlt-monitor",
            topics = {"${app.kafka.topics.pedidos}.DLT", "${app.kafka.topics.inventario}.DLT"},
            groupId = "dlt-monitor")
    public void dlt(ConsumerRecord<String, String> record) {
        var causa = record.headers().lastHeader("kafka_dlt-exception-message");
        log.error("[DLT] topico={} particion={} offset={} clave={} causa={} valor={}",
                record.topic(), record.partition(), record.offset(), record.key(),
                causa == null ? "?" : new String(causa.value()), record.value());
    }

    PedidoKafkaEvento leerPedido(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            throw new EventoInvalidoException("Evento de pedido vacio");
        }
        PedidoKafkaEvento evento = json.readValue(record.value(), PedidoKafkaEvento.class);
        if (evento.pedidoId() == null || evento.estado() == null) {
            throw new EventoInvalidoException("Evento de pedido sin pedidoId o estado: " + record.value());
        }
        return evento;
    }
}
