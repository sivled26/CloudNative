package com.example.redNorte.demo.messaging;

import com.example.redNorte.demo.dto.KafkaEventos.InventarioKafkaEvento;
import com.example.redNorte.demo.dto.KafkaEventos.PedidoKafkaEvento;
import com.example.redNorte.demo.model.Pedido;
import com.example.redNorte.demo.model.Productos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * Productor Kafka. Publica solo despues de que la transaccion de la BD se confirma,
 * y un fallo de Kafka no rompe la operacion de negocio.
 */
@Component
public class KafkaEventoPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventoPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;
    private final String topicoPedidos;
    private final String topicoInventario;

    public KafkaEventoPublisher(KafkaTemplate<String, String> kafka, JsonMapper json,
                                @Value("${app.kafka.topics.pedidos}") String topicoPedidos,
                                @Value("${app.kafka.topics.inventario}") String topicoInventario) {
        this.kafka = kafka;
        this.json = json;
        this.topicoPedidos = topicoPedidos;
        this.topicoInventario = topicoInventario;
    }

    /** La clave es el id del pedido: sus eventos van a la misma particion y mantienen el orden. */
    public void publicarPedido(Pedido pedido) {
        PedidoKafkaEvento evento = new PedidoKafkaEvento(UUID.randomUUID().toString(), pedido.getId(),
                pedido.getEstado().name(), pedido.getTotal(), Instant.now().toString());
        publicar(topicoPedidos, String.valueOf(pedido.getId()), evento);
    }

    /** La clave es el id del producto: con cleanup.policy=compact queda el ultimo stock de cada uno. */
    public void publicarInventario(Productos producto) {
        InventarioKafkaEvento evento = new InventarioKafkaEvento(UUID.randomUUID().toString(), producto.getId(),
                producto.getNombre(), producto.getStock() == null ? 0 : producto.getStock(), Instant.now().toString());
        publicar(topicoInventario, String.valueOf(producto.getId()), evento);
    }

    /** Tombstone (valor null): la compactacion elimina la clave del producto borrado. */
    public void publicarProductoEliminado(Long productoId) {
        despuesDelCommit(() -> enviar(topicoInventario, String.valueOf(productoId), null));
    }

    private void publicar(String topico, String clave, Object evento) {
        String valor = json.writeValueAsString(evento);
        despuesDelCommit(() -> enviar(topico, clave, valor));
    }

    private void despuesDelCommit(Runnable accion) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            accion.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                accion.run();
            }
        });
    }

    private void enviar(String topico, String clave, String valor) {
        try {
            kafka.send(topico, clave, valor).whenComplete((resultado, error) -> {
                if (error != null) {
                    log.error("No se pudo publicar en {} clave={}: {}", topico, clave, error.getMessage());
                } else {
                    log.info("Kafka publicado topico={} particion={} offset={} clave={}", topico,
                            resultado.getRecordMetadata().partition(), resultado.getRecordMetadata().offset(), clave);
                }
            });
        } catch (Exception e) {
            log.error("No se pudo publicar en {} clave={}: {}", topico, clave, e.getMessage());
        }
    }
}
