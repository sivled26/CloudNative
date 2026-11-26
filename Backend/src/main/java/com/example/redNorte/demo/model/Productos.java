package com.example.redNorte.demo.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "productos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Productos {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(length = 1000)
    private String descripcion;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(nullable = false, precision = 10, scale = 2)
    private int precio;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    /** Unidades disponibles. Se descuenta al confirmar un pedido y se repone si se cancela. */
    @Builder.Default
    @Column(nullable = false, columnDefinition = "INT NOT NULL DEFAULT 0")
    private Integer stock = 0;
}
