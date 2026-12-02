package com.example.redNorte.notificaciones.kafka;

import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;
import tools.jackson.core.JacksonException;

/**
 * Manejo de errores de todos los @KafkaListener:
 *  - errores transitorios: 3 reintentos con espera exponencial (1 s, 2 s, 4 s)
 *  - JSON mal formado o evento invalido: no se reintenta, va directo a la DLT
 *  - al agotar reintentos el mensaje se publica en <topico>.DLT (misma particion)
 * Asi un mensaje defectuoso nunca bloquea la particion ni detiene el consumidor.
 */
@Configuration
public class KafkaErrorConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorConfig.class);

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", record.partition()));

        ExponentialBackOff backOff = new ExponentialBackOff(1000L, 2.0);
        backOff.setMaxAttempts(3);

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(EventoInvalidoException.class, JacksonException.class);
        handler.setRetryListeners((record, ex, intento) ->
                log.warn("Reintento {} topico={} particion={} offset={}: {}", intento, record.topic(),
                        record.partition(), record.offset(), ex.getMessage()));
        return handler;
    }
}
