package com.example.Dentmarc.repository;

import com.example.Dentmarc.models.Categoria;
import com.example.Dentmarc.models.Producto;
import com.example.Dentmarc.models.enums.EstadoProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Long id);

    Optional<Producto> findByNombre(String nombre);

    Optional<Producto> findBySKU(String SKU);

    List<Producto> findByEstadoProducto(EstadoProducto estadoProducto);

    // Antes era findByCategoriaProducto(CategoriaProducto): la categoria ahora es una entidad
    List<Producto> findByCategoria(Categoria categoria);

    List<Producto> findAllByOrderByIdDesc();

    long countByEstadoProducto(EstadoProducto estadoProducto);

    long countByCategoria_Id(Long idCategoria);

    // Productos que necesitan reposicion (los que menos stock tienen primero)
    List<Producto> findTop4ByEstadoProductoNotOrderByCantidadAsc(EstadoProducto estadoProducto);
}
