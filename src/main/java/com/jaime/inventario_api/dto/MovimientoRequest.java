package com.jaime.inventario_api.dto;

import com.jaime.inventario_api.model.TipoMovimiento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * ENTRADA suma unidades, SALIDA las resta y AJUSTE fija el stock al valor indicado (recuento físico).
 */
public record MovimientoRequest(
        @NotNull(message = "El producto es obligatorio")
        Long productoId,

        @NotNull(message = "El tipo es obligatorio (ENTRADA, SALIDA o AJUSTE)")
        TipoMovimiento tipo,

        @NotNull(message = "La cantidad es obligatoria")
        @PositiveOrZero(message = "La cantidad no puede ser negativa")
        Integer cantidad,

        @Size(max = 200, message = "El motivo no puede superar 200 caracteres")
        String motivo
) {}
