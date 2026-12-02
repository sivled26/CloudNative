package com.example.redNorte.demo.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declaracion de los topicos que usa este servicio. Son los mismos parametros que
 * crea kafka-init en docker-compose.kafka.yml: si el topico ya existe no se modifica,
 * y si no existe (por ejemplo al correr sin kafka-init) se crea igual.
 *
 * pedidos.eventos    historial de pedidos: 3 particiones (clave = pedidoId), se borra a los 7 dias.
 * inventario.eventos estado actual del stock: compactado, queda el ultimo valor por productoId.
 */
@Configuration
public class KafkaConfig {

    private static final int REPLICAS = 2;
    private static final String SIETE_DIAS_MS = "604800000";

    @Bean
    public NewTopic pedidosTopic(@Value("${app.kafka.topics.pedidos}") String nombre) {
        return TopicBuilder.name(nombre)
                .partitions(3)
                .replicas(REPLICAS)
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .config(TopicConfig.RETENTION_MS_CONFIG, SIETE_DIAS_MS)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "1")
                .build();
    }

    @Bean
    public NewTopic inventarioTopic(@Value("${app.kafka.topics.inventario}") String nombre) {
        return TopicBuilder.name(nombre)
                .partitions(2)
                .replicas(REPLICAS)
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_COMPACT)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "1")
                .build();
    }
}
