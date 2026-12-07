package com.jaime.inventario_api.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Datos para crear o actualizar un producto.
 * El stock no se modifica aquí: solo cambia mediante movimientos de stock, para que quede trazado.
 * Al crear, {@code stockInicial} genera automáticamente un movimiento de ENTRADA.
 */
public record ProductoRequest(
        @NotBlank(message = "El SKU es obligatorio")
        @Size(max = 40, message = "El SKU no puede superar 40 caracteres")
        String sku,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
        String nombre,

        String descripcion,

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
        @Digits(integer = 8, fraction = 2, message = "Precio con formato no válido (máx. 8 enteros y 2 decimales)")
        BigDecimal precio,

        @PositiveOrZero(message = "El stock mínimo no puede ser negativo")
        Integer stockMinimo,

        @PositiveOrZero(message = "El stock inicial no puede ser negativo")
        Integer stockInicial,

        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId
) {}
