package com.example.redNorte.notificaciones.kafka;

import com.example.redNorte.notificaciones.kafka.servicio.InventarioService;
import com.example.redNorte.notificaciones.kafka.servicio.PedidoEventoService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class EventosKafkaConsumerTest {

    private final PedidoEventoService pedidos = mock(PedidoEventoService.class);
    private final InventarioService inventario = mock(InventarioService.class);
    private final EventosKafkaConsumer consumer =
            new EventosKafkaConsumer(JsonMapper.builder().build(), pedidos, inventario);

    private ConsumerRecord<String, String> record(String topico, String clave, String valor) {
        return new ConsumerRecord<>(topico, 0, 0L, clave, valor);
    }

    @Test
    void pedidoValidoSeDelegaAlServicio() {
        String json = "{\"eventoId\":\"e1\",\"pedidoId\":7,\"estado\":\"ENVIADO\",\"total\":15990,\"fecha\":\"2026-12-01T10:00:00Z\"}";
        consumer.notificar(record("pedidos.eventos", "7", json));
        verify(pedidos).notificarCliente(new PedidoKafkaEvento("e1", 7L, "ENVIADO", 15990, "2026-12-01T10:00:00Z"));
    }

    @Test
    void pedidoSinEstadoEsInvalido() {
        String json = "{\"eventoId\":\"e1\",\"pedidoId\":7}";
        assertThatThrownBy(() -> consumer.notificar(record("pedidos.eventos", "7", json)))
                .isInstanceOf(EventoInvalidoException.class);
        verify(pedidos, never()).notificarCliente(any());
    }

    @Test
    void jsonMalFormadoLanzaJacksonException() {
        assertThatThrownBy(() -> consumer.auditar(record("pedidos.eventos", "7", "no-es-json")))
                .isInstanceOf(JacksonException.class);
    }

    @Test
    void jsonSerializadoDosVecesEsRechazado() {
        // Lo que producia el JsonSerializer sobre un String: un texto JSON entre comillas
        String dobleSerializado = "\"{\\\"pedidoId\\\":7,\\\"estado\\\":\\\"ENVIADO\\\"}\"";
        assertThatThrownBy(() -> consumer.notificar(record("pedidos.eventos", "7", dobleSerializado)))
                .isInstanceOf(JacksonException.class);
    }

    @Test
    void tombstoneDeInventarioMarcaProductoEliminado() {
        consumer.revisarStock(record("inventario.eventos", "3", null));
        verify(inventario).productoEliminado("3");
        verify(inventario, never()).revisarStock(any());
    }

    @Test
    void inventarioValidoSeRevisa() {
        String json = "{\"eventoId\":\"e2\",\"productoId\":3,\"nombre\":\"Catan\",\"stock\":2,\"fecha\":\"x\"}";
        consumer.revisarStock(record("inventario.eventos", "3", json));
        verify(inventario).revisarStock(new InventarioKafkaEvento("e2", 3L, "Catan", 2, "x"));
    }

    @Test
    void servicioDeInventarioDetectaStockBajo() {
        InventarioService servicio = new InventarioService(5);
        assertThat(servicio.revisarStock(new InventarioKafkaEvento("e", 1L, "Silla", 5, "x"))).isTrue();
        assertThat(servicio.revisarStock(new InventarioKafkaEvento("e", 1L, "Silla", 6, "x"))).isFalse();
    }
}
