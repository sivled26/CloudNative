package com.example.redNorte.demo.service;

import com.example.redNorte.demo.dto.PedidoDtos.PedidoDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Deque;
import java.util.concurrent.ConcurrentLinkedDeque;

@Slf4j
@Service
public class PedidoPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final Deque<Long> marcas = new ConcurrentLinkedDeque<>();

    @Value("${app.pedidos.umbral-kafka:500}")    private int umbral;
    @Value("${app.pedidos.ventana-segundos:60}") private int ventanaSegundos;
    @Value("${app.kafka.topics.pedidos}")        private String topicPedidos;
    @Value("${rabbit.exchanges.direct}")         private String exchangeDirect;
    @Value("${rabbit.routing.pedidos}")          private String routingPedidos;

    public PedidoPublisher(KafkaTemplate<String, Object> kafkaTemplate, RabbitTemplate rabbitTemplate) {
        this.kafkaTemplate = kafkaTemplate;
        this.rabbitTemplate = rabbitTemplate;
    }

    /** Más de {umbral} pedidos en la ventana -> Kafka; si no -> RabbitMQ. */
    public String publicar(PedidoDto pedido) {
        int enVentana = registrarYContar();

        if (enVentana > umbral) {
            try {
                kafkaTemplate.send(topicPedidos, String.valueOf(pedido.id()), pedido);
                log.info("Pedido {} -> KAFKA ({} pedidos en {}s)", pedido.id(), enVentana, ventanaSegundos);
                return "KAFKA";
            } catch (Exception e) {
                log.warn("Kafka no disponible, se usa RabbitMQ: {}", e.getMessage());
            }
        }
        rabbitTemplate.convertAndSend(exchangeDirect, routingPedidos, pedido);
        log.info("Pedido {} -> RABBITMQ ({} pedidos en {}s)", pedido.id(), enVentana, ventanaSegundos);
        return "RABBITMQ";
    }

    private int registrarYContar() {
        long ahora = System.currentTimeMillis();
        long limite = ahora - ventanaSegundos * 1000L;
        marcas.addLast(ahora);
        while (!marcas.isEmpty() && marcas.peekFirst() < limite) {
            marcas.pollFirst();
        }
        return marcas.size();
    }
}