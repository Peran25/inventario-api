package com.jaime.inventario_api.dto;

import com.jaime.inventario_api.model.MovimientoStock;
import com.jaime.inventario_api.model.TipoMovimiento;

import java.time.LocalDateTime;

public record MovimientoResponse(
        Long id,
        Long productoId,
        String productoSku,
        String usuario,
        TipoMovimiento tipo,
        Integer cantidad,
        String motivo,
        LocalDateTime fecha
) {
    public static MovimientoResponse de(MovimientoStock m) {
        return new MovimientoResponse(
                m.getId(), m.getProducto().getId(), m.getProducto().getSku(),
                m.getUsuario().getUsername(), m.getTipo(), m.getCantidad(), m.getMotivo(), m.getFecha());
    }
}
