package com.jaime.inventario_api.repository;

import com.jaime.inventario_api.model.MovimientoStock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {

    @EntityGraph(attributePaths = {"producto", "usuario"})
    Page<MovimientoStock> findByProductoId(Long productoId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"producto", "usuario"})
    Page<MovimientoStock> findAll(Pageable pageable);

    boolean existsByProductoId(Long productoId);
}
