package com.jaime.inventario_api.dto;

import com.jaime.inventario_api.model.Producto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductoResponse(
        Long id,
        String sku,
        String nombre,
        String descripcion,
        BigDecimal precio,
        Integer stock,
        Integer stockMinimo,
        boolean bajoStock,
        CategoriaResponse categoria,
        LocalDateTime creadoEn
) {
    public static ProductoResponse de(Producto p) {
        return new ProductoResponse(
                p.getId(), p.getSku(), p.getNombre(), p.getDescripcion(), p.getPrecio(),
                p.getStock(), p.getStockMinimo(), p.getStock() <= p.getStockMinimo(),
                CategoriaResponse.de(p.getCategoria()), p.getCreadoEn());
    }
}
