package com.jaime.inventario_api.dto;

import java.math.BigDecimal;

/** Filtros opcionales del listado de productos (todos se combinan con AND). */
public record ProductoFiltro(
        String nombre,
        Long categoriaId,
        BigDecimal precioMin,
        BigDecimal precioMax,
        Boolean bajoStock
) {}
