package com.example.redNorte.demo.repository;

import com.example.redNorte.demo.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findByClienteIdOrderByFechaCreacionDesc(String clienteId);

    List<Pedido> findAllByOrderByFechaCreacionDesc();
}
