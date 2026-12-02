package com.example.redNorte.demo.service;

import com.example.redNorte.demo.dto.PedidoDtos.PedidoCreadoDto;
import com.example.redNorte.demo.messaging.EnrutadorMensajeria;
import com.example.redNorte.demo.dto.PedidoDtos.CambiarEstadoRequest;
import com.example.redNorte.demo.dto.PedidoDtos.CrearPedidoRequest;
import com.example.redNorte.demo.dto.PedidoDtos.EventoDto;
import com.example.redNorte.demo.dto.PedidoDtos.ItemDto;
import com.example.redNorte.demo.dto.PedidoDtos.ItemRequest;
import com.example.redNorte.demo.dto.PedidoDtos.PedidoDto;
import com.example.redNorte.demo.dto.PedidoDtos.ProductoVendidoDto;
import com.example.redNorte.demo.dto.PedidoDtos.ResumenDto;
import com.example.redNorte.demo.dto.PedidoDtos.StockBajoDto;
import com.example.redNorte.demo.messaging.EventoPublisher;
import com.example.redNorte.demo.messaging.KafkaEventoPublisher;
import com.example.redNorte.demo.model.EstadoPedido;
import com.example.redNorte.demo.model.Pedido;
import com.example.redNorte.demo.model.PedidoEvento;
import com.example.redNorte.demo.model.PedidoItem;
import com.example.redNorte.demo.model.Productos;
import com.example.redNorte.demo.repository.PedidoRepository;
import com.example.redNorte.demo.repository.ProductosRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lógica de pedidos: compra desde el carrito, seguimiento por estados y métricas de ventas.
 * Cada cambio publica un evento en RabbitMQ (EventoPublisher) que procesa ms-notificaciones.
 */
@Service
@RequiredArgsConstructor
public class PedidoService {

    /** Días hábiles estimados para la entrega desde que se confirma el pedido. */
    private static final int DIAS_ENTREGA = 5;
    /** Bajo este número de unidades un producto aparece como "stock bajo". */
    private static final int UMBRAL_STOCK_BAJO = 5;
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private final PedidoRepository pedidoRepository;
    private final ProductosRepository productosRepository;
    private final EventoPublisher eventoPublisher;
    private final KafkaEventoPublisher kafkaPublisher;
    private final EnrutadorMensajeria enrutador;

    // ---------- Cliente ----------

    /** Crea el pedido: valida stock, lo descuenta, calcula el total con los precios de la BD. */
    @Transactional
    public PedidoCreadoDto crear(String clienteId, String nombre, String email, CrearPedidoRequest req) {
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        for (ItemRequest item : req.items()) {
            cantidades.merge(item.productoId(), item.cantidad(), Integer::sum);
        }

        Pedido pedido = new Pedido();
        int total = 0;
        for (Map.Entry<Long, Integer> e : cantidades.entrySet()) {
            Productos producto = productosRepository.findById(e.getKey())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "El producto " + e.getKey() + " no existe"));
            int cantidad = e.getValue();
            int stock = producto.getStock() == null ? 0 : producto.getStock();
            if (stock < cantidad) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No hay stock suficiente de " + producto.getNombre() + " (quedan " + stock + ")");
            }
            producto.setStock(stock - cantidad);
            kafkaPublisher.publicarInventario(producto);
            pedido.getItems().add(new PedidoItem(producto.getId(), producto.getNombre(), producto.getPrecio(), cantidad));
            total += producto.getPrecio() * cantidad;
        }

        pedido.setClienteId(clienteId);
        pedido.setClienteNombre(nombre);
        pedido.setClienteEmail(email);
        pedido.setDireccionEnvio(req.direccionEnvio().trim());
        pedido.setEstado(EstadoPedido.CONFIRMADO);
        pedido.setUbicacionActual("Bodega Level Up Gamer");
        pedido.setTotal(total);
        pedido.setFechaCreacion(Instant.now());
        pedido.setFechaEstimadaEntrega(LocalDate.now(ZONA).plusDays(DIAS_ENTREGA));
        pedido.getHistorial().add(new PedidoEvento(EstadoPedido.CONFIRMADO,
                "Recibimos tu pedido y el pago fue confirmado", "Bodega Level Up Gamer"));
                pedidoRepository.save(pedido);

        // Mensajería asíncrona: según la carga, el pedido sale por RabbitMQ o por Kafka.
        String canal = enrutador.elegirCanal();
        if (EnrutadorMensajeria.KAFKA.equals(canal)) {
            // Alta carga: evento al tópico pedidos.eventos (lo consume ms-notificaciones)
            kafkaPublisher.publicarPedido(pedido);
        } else {
            // Carga normal: ticket y notificación por RabbitMQ (colas q.tickets y q.notificaciones)
            eventoPublisher.publicarTicket("Pedido #" + pedido.getId() + " de " + email + " por $" + total);
            eventoPublisher.publicarNotificacion("Pedido #" + pedido.getId() + " confirmado para " + email);
        }
        return new PedidoCreadoDto(aDto(pedido), canal);
    }

    @Transactional(readOnly = true)
    public List<PedidoDto> misPedidos(String clienteId) {
        return pedidoRepository.findByClienteIdOrderByFechaCreacionDesc(clienteId).stream().map(this::aDto).toList();
    }

    /** Un pedido: el dueño puede verlo; ADMIN y SUPERVISOR pueden ver cualquiera. */
    @Transactional(readOnly = true)
    public PedidoDto obtener(Long id, String clienteId, boolean puedeVerTodos) {
        Pedido pedido = buscar(id);
        if (!puedeVerTodos && !pedido.getClienteId().equals(clienteId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este pedido no es tuyo");
        }
        return aDto(pedido);
    }

    // ---------- Administración ----------

    @Transactional(readOnly = true)
    public List<PedidoDto> listarTodos() {
        return pedidoRepository.findAllByOrderByFechaCreacionDesc().stream().map(this::aDto).toList();
    }

    /** Avanza el estado del pedido y agrega una actualización al seguimiento. */
    @Transactional
    public PedidoDto cambiarEstado(Long id, CambiarEstadoRequest req) {
        Pedido pedido = buscar(id);
        EstadoPedido nuevo;
        try {
            nuevo = EstadoPedido.valueOf(req.estado().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado desconocido: " + req.estado());
        }
        if (!pedido.getEstado().puedePasarA(nuevo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede pasar de " + pedido.getEstado().getDescripcion() + " a " + nuevo.getDescripcion());
        }

        if (nuevo == EstadoPedido.CANCELADO) {
            reponerStock(pedido);
        }
        String ubicacion = tieneTexto(req.ubicacion()) ? req.ubicacion().trim() : ubicacionPorDefecto(nuevo, pedido);
        String descripcion = tieneTexto(req.nota()) ? req.nota().trim() : nuevo.getDescripcion();

        pedido.setEstado(nuevo);
        pedido.setUbicacionActual(ubicacion);
        pedido.getHistorial().add(new PedidoEvento(nuevo, descripcion, ubicacion));
        pedidoRepository.save(pedido);
        kafkaPublisher.publicarPedido(pedido);

        eventoPublisher.publicarNotificacion("Pedido #" + id + " de " + pedido.getClienteEmail()
                + ": " + nuevo.getDescripcion() + " (" + ubicacion + ")");
        if (nuevo == EstadoPedido.ENTREGADO) {
            // Documento (boleta) por el exchange topic.
            eventoPublisher.publicarDocumento("Boleta del pedido #" + id + " por $" + pedido.getTotal());
        }
        return aDto(pedido);
    }

    /** Métricas para el dashboard: ventas, pedidos por estado, más vendidos y stock bajo. */
    @Transactional(readOnly = true)
    public ResumenDto resumen() {
        List<Pedido> pedidos = pedidoRepository.findAll();
        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (EstadoPedido e : EstadoPedido.values()) porEstado.put(e.name(), 0L);

        long ventas = 0, unidades = 0, validos = 0, enCurso = 0;
        Map<Long, ProductoVendidoDto> vendidos = new HashMap<>();
        for (Pedido p : pedidos) {
            porEstado.merge(p.getEstado().name(), 1L, Long::sum);
            if (p.getEstado() == EstadoPedido.CANCELADO) continue;
            validos++;
            ventas += p.getTotal();
            if (p.getEstado() != EstadoPedido.ENTREGADO) enCurso++;
            for (PedidoItem i : p.getItems()) {
                unidades += i.getCantidad();
                long ingresos = (long) i.getPrecioUnitario() * i.getCantidad();
                vendidos.merge(i.getProductoId(),
                        new ProductoVendidoDto(i.getProductoId(), i.getNombre(), i.getCantidad(), ingresos),
                        (a, b) -> new ProductoVendidoDto(a.productoId(), a.nombre(),
                                a.unidades() + b.unidades(), a.ingresos() + b.ingresos()));
            }
        }
        List<ProductoVendidoDto> masVendidos = new ArrayList<>(vendidos.values());
        masVendidos.sort(Comparator.comparingLong(ProductoVendidoDto::unidades).reversed());
        if (masVendidos.size() > 5) masVendidos = masVendidos.subList(0, 5);

        List<StockBajoDto> stockBajo = productosRepository.findAll().stream()
                .filter(p -> p.getStock() == null || p.getStock() <= UMBRAL_STOCK_BAJO)
                .sorted(Comparator.comparingInt(p -> p.getStock() == null ? 0 : p.getStock()))
                .map(p -> new StockBajoDto(p.getId(), p.getNombre(), p.getStock() == null ? 0 : p.getStock()))
                .toList();

        long ticketPromedio = validos == 0 ? 0 : ventas / validos;
        return new ResumenDto(pedidos.size(), ventas, unidades, ticketPromedio, enCurso,
                porEstado, masVendidos, stockBajo);
    }

    // ---------- Internos ----------

    private Pedido buscar(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pedido " + id + " no existe"));
    }

    private void reponerStock(Pedido pedido) {
        for (PedidoItem i : pedido.getItems()) {
            productosRepository.findById(i.getProductoId()).ifPresent(p -> {
                p.setStock((p.getStock() == null ? 0 : p.getStock()) + i.getCantidad());
                kafkaPublisher.publicarInventario(p);
            });
        }
    }

    private static String ubicacionPorDefecto(EstadoPedido estado, Pedido pedido) {
        return switch (estado) {
            case CONFIRMADO, EN_PREPARACION -> "Bodega Level Up Gamer";
            case ENVIADO -> "Centro de distribución";
            case EN_CAMINO -> "En reparto";
            case ENTREGADO -> pedido.getDireccionEnvio();
            case CANCELADO -> "Pedido cancelado";
        };
    }

    private PedidoDto aDto(Pedido p) {
        List<ItemDto> items = p.getItems().stream()
                .map(i -> new ItemDto(i.getProductoId(), i.getNombre(), i.getPrecioUnitario(), i.getCantidad(),
                        i.getPrecioUnitario() * i.getCantidad()))
                .toList();
        List<EventoDto> historial = p.getHistorial().stream()
                .map(e -> new EventoDto(e.getEstado().name(), e.getEstado().getDescripcion(), e.getDescripcion(),
                        e.getUbicacion(), e.getFecha().toString()))
                .toList();
        return new PedidoDto(p.getId(), p.getClienteNombre(), p.getClienteEmail(), p.getDireccionEnvio(),
                p.getEstado().name(), p.getEstado().getDescripcion(), p.getUbicacionActual(), p.getTotal(),
                p.getFechaCreacion().toString(),
                p.getFechaEstimadaEntrega() == null ? null : p.getFechaEstimadaEntrega().toString(),
                items, historial);
    }

    private static boolean tieneTexto(String s) {
        return s != null && !s.isBlank();
    }
}
