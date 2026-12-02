package com.example.redNorte.demo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/** DTOs de pedidos. Las fechas viajan como texto ISO-8601. */
public final class PedidoDtos {

    // ---------- Entrada ----------

    /** POST /api/pedidos: lo que manda el carrito. Los precios los pone el backend, no el cliente. */
    public record CrearPedidoRequest(
            @NotEmpty(message = "El pedido debe tener al menos un producto")
            List<@Valid ItemRequest> items,

            @NotBlank(message = "La dirección de envío es obligatoria")
            @Size(max = 300, message = "La dirección no puede superar 300 caracteres")
            String direccionEnvio) {
    }

    public record ItemRequest(
            @NotNull(message = "Falta el producto") Long productoId,
            @Min(value = 1, message = "La cantidad mínima es 1")
            @Max(value = 50, message = "La cantidad máxima por producto es 50")
            int cantidad) {
    }

    /** PATCH /api/pedidos/{id}/estado (ADMIN). */
    public record CambiarEstadoRequest(
            @NotBlank(message = "El estado es obligatorio") String estado,
            @Size(max = 200, message = "La ubicación no puede superar 200 caracteres") String ubicacion,
            @Size(max = 300, message = "La nota no puede superar 300 caracteres") String nota) {
    }

    // ---------- Salida ----------

    public record ItemDto(Long productoId, String nombre, int precioUnitario, int cantidad, int subtotal) {
    }

    public record EventoDto(String estado, String estadoTexto, String descripcion, String ubicacion, String fecha) {
    }

    public record PedidoDto(
            Long id,
            String clienteNombre,
            String clienteEmail,
            String direccionEnvio,
            String estado,
            String estadoTexto,
            String ubicacionActual,
            int total,
            String fechaCreacion,
            String fechaEstimadaEntrega,
            List<ItemDto> items,
            List<EventoDto> historial) {
    }

    /** Un producto en el ranking de más vendidos. */
    public record ProductoVendidoDto(Long productoId, String nombre, long unidades, long ingresos) {
    }

    /** Un producto con poco stock. */
    public record StockBajoDto(Long productoId, String nombre, int stock) {
    }

    /** GET /api/pedidos/resumen: métricas para el dashboard del administrador. */
    public record ResumenDto(
            long totalPedidos,
            long ventasTotales,
            long unidadesVendidas,
            long ticketPromedio,
            long pedidosEnCurso,
            Map<String, Long> pedidosPorEstado,
            List<ProductoVendidoDto> masVendidos,
            List<StockBajoDto> stockBajo) {
    }

    private PedidoDtos() {
    }
    /** Respuesta al crear un pedido: el pedido y por qué broker se envió. */
    public record PedidoCreadoDto(PedidoDto pedido, String canal) {}
}
