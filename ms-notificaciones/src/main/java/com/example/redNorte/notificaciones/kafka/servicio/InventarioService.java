package com.example.redNorte.notificaciones.kafka.servicio;

import com.example.redNorte.notificaciones.kafka.InventarioKafkaEvento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Logica de negocio del inventario: detecta stock bajo. No depende de Kafka. */
@Service
public class InventarioService {

    private static final Logger log = LoggerFactory.getLogger(InventarioService.class);

    private final int umbralStockBajo;

    public InventarioService(@Value("${app.inventario.umbral-stock-bajo:5}") int umbralStockBajo) {
        this.umbralStockBajo = umbralStockBajo;
    }

    /** Devuelve true si el producto quedo con stock bajo. */
    public boolean revisarStock(InventarioKafkaEvento evento) {
        boolean bajo = evento.stock() <= umbralStockBajo;
        if (bajo) {
            log.warn("[inventario] STOCK BAJO producto={} {}: quedan {}",
                    evento.productoId(), evento.nombre(), evento.stock());
        } else {
            log.info("[inventario] producto={} {}: stock {}", evento.productoId(), evento.nombre(), evento.stock());
        }
        return bajo;
    }

    public void productoEliminado(String productoId) {
        log.info("[inventario] producto={} eliminado", productoId);
    }
}
