package com.example.redNorte.kafkaadmin.service;

import org.apache.kafka.common.KafkaFuture;

import java.util.concurrent.ExecutionException;

/** Espera un KafkaFuture y relanza la causa real para que GlobalExceptionHandler la traduzca. */
final class KafkaFutures {

    private KafkaFutures() {
    }

    static <T> T esperar(KafkaFuture<T> futuro) {
        try {
            return futuro.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operacion interrumpida", e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException causa) {
                throw causa;
            }
            throw new IllegalStateException(e.getCause());
        }
    }
}
