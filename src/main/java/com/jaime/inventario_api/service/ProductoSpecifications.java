package com.jaime.inventario_api.service;

import com.jaime.inventario_api.dto.ProductoFiltro;
import com.jaime.inventario_api.model.Producto;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** Construye la consulta dinámica del listado de productos a partir de los filtros recibidos. */
final class ProductoSpecifications {

    private ProductoSpecifications() {}

    static Specification<Producto> conFiltro(ProductoFiltro f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.nombre() != null && !f.nombre().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nombre")), "%" + f.nombre().trim().toLowerCase() + "%"));
            }
            if (f.categoriaId() != null) {
                p.add(cb.equal(root.get("categoria").get("id"), f.categoriaId()));
            }
            if (f.precioMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.get("precio"), f.precioMin()));
            }
            if (f.precioMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.get("precio"), f.precioMax()));
            }
            if (Boolean.TRUE.equals(f.bajoStock())) {
                p.add(cb.lessThanOrEqualTo(root.get("stock"), root.<Integer>get("stockMinimo")));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }
}
