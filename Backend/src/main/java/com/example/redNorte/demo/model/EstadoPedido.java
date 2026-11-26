package com.example.redNorte.demo.model;

/**
 * Estados por los que pasa un pedido, en orden. CANCELADO solo se permite antes de ENVIADO.
 */
public enum EstadoPedido {
    CONFIRMADO("Pedido confirmado"),
    EN_PREPARACION("En preparación"),
    ENVIADO("Enviado"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    private final String descripcion;

    EstadoPedido(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /** Solo se avanza hacia adelante; se puede cancelar mientras no haya salido de bodega. */
    public boolean puedePasarA(EstadoPedido siguiente) {
        if (this == ENTREGADO || this == CANCELADO) return false;
        if (siguiente == CANCELADO) return this == CONFIRMADO || this == EN_PREPARACION;
        return siguiente.ordinal() > this.ordinal();
    }
}
