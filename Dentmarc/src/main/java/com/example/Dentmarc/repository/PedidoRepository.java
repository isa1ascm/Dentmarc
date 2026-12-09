package com.example.Dentmarc.repository;

import com.example.Dentmarc.models.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findAllByUsuario_IdOrderByFechaDesc(Long usuarioId);

    Optional<Pedido> findByIdAndUsuario_Id(Long id, Long usuarioId);
}
