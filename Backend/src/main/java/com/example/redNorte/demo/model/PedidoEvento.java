package com.example.redNorte.demo.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Una actualización en el seguimiento del pedido (cambio de estado, ubicación, nota). */
@Entity
@Table(name = "pedido_eventos")
@Getter
@Setter
@NoArgsConstructor
public class PedidoEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoPedido estado;

    @Column(length = 300)
    private String descripcion;

    @Column(length = 200)
    private String ubicacion;

    @Column(nullable = false)
    private Instant fecha;

    public PedidoEvento(EstadoPedido estado, String descripcion, String ubicacion) {
        this.estado = estado;
        this.descripcion = descripcion;
        this.ubicacion = ubicacion;
        this.fecha = Instant.now();
    }
}
