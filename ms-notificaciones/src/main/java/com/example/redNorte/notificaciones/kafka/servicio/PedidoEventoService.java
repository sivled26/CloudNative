package com.example.redNorte.notificaciones.kafka.servicio;

import com.example.redNorte.notificaciones.kafka.PedidoKafkaEvento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Logica de negocio de los eventos de pedido. No sabe nada de Kafka:
 * recibe el DTO ya validado desde el consumidor.
 */
@Service
public class PedidoEventoService {

    private static final Logger log = LoggerFactory.getLogger(PedidoEventoService.class);

    /** Avisa al cliente del cambio de estado de su pedido. */
    public String notificarCliente(PedidoKafkaEvento evento) {
        String mensaje = switch (evento.estado()) {
            case "CONFIRMADO" -> "Recibimos y confirmamos tu pedido #" + evento.pedidoId();
            case "EN_PREPARACION" -> "Tu pedido #" + evento.pedidoId() + " se esta preparando";
            case "ENVIADO", "EN_CAMINO" -> "Tu pedido #" + evento.pedidoId() + " va en camino";
            case "ENTREGADO" -> "Tu pedido #" + evento.pedidoId() + " fue entregado";
            case "CANCELADO" -> "Tu pedido #" + evento.pedidoId() + " fue cancelado";
            default -> "Tu pedido #" + evento.pedidoId() + " cambio a " + evento.estado();
        };
        log.info("[notificaciones] {}", mensaje);
        return mensaje;
    }

    /** Deja registro de auditoria del evento. */
    public void auditar(PedidoKafkaEvento evento) {
        log.info("[auditoria] evento={} pedido={} estado={} total={} fecha={}",
                evento.eventoId(), evento.pedidoId(), evento.estado(), evento.total(), evento.fecha());
    }
}
