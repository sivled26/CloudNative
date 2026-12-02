package com.example.redNorte.demo.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Decide por qué broker sale cada pedido según la carga:
 * - hasta {umbral} pedidos en los últimos {ventana} segundos -> RabbitMQ (carga normal)
 * - desde el siguiente -> Kafka (alta carga: aguanta mucho más volumen)
 * Es una "ventana deslizante": los pedidos más viejos que la ventana se descartan,
 * así que cuando baja la carga vuelve solo a RabbitMQ.
 */
@Component
public class EnrutadorMensajeria {

    public static final String RABBITMQ = "RABBITMQ";
    public static final String KAFKA = "KAFKA";

    private static final Logger log = LoggerFactory.getLogger(EnrutadorMensajeria.class);

    private final int umbral;
    private final long ventanaMs;
    /** Momento (en ms) de cada pedido que está dentro de la ventana. */
    private final Deque<Long> pedidosEnVentana = new ArrayDeque<>();

    public EnrutadorMensajeria(@Value("${app.mensajeria.umbral:100}") int umbral,
                               @Value("${app.mensajeria.ventana-segundos:60}") int ventanaSegundos) {
        this.umbral = umbral;
        this.ventanaMs = ventanaSegundos * 1000L;
    }

    /** synchronized: si llegan muchos pedidos a la vez, se cuentan de a uno sin errores. */
    public synchronized String elegirCanal() {
        long ahora = System.currentTimeMillis();

        // 1. Saca los pedidos que ya quedaron fuera de la ventana
        while (!pedidosEnVentana.isEmpty() && pedidosEnVentana.peekFirst() < ahora - ventanaMs) {
            pedidosEnVentana.pollFirst();
        }
        // 2. Registra este pedido
        pedidosEnVentana.addLast(ahora);

        // 3. Decide
        int cantidad = pedidosEnVentana.size();
        String canal = cantidad <= umbral ? RABBITMQ : KAFKA;
        log.info("Pedido {} en la ventana (umbral {}) -> {}", cantidad, umbral, canal);
        return canal;
    }
}