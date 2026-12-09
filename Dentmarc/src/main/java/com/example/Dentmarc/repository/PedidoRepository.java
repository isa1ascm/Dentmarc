package com.example.Dentmarc.repository;

import com.example.Dentmarc.models.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findAllByUsuario_IdOrderByFechaDesc(Long usuarioId);
}
