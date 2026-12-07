package com.jaime.inventario_api.controller;

import com.jaime.inventario_api.dto.*;
import com.jaime.inventario_api.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
@Tag(name = "Productos")
public class ProductoController {

    private final ProductoService service;

    @GetMapping
    @Operation(summary = "Listar productos con filtros y paginación",
            description = "Ejemplo: /api/productos?nombre=monitor&categoriaId=1&precioMax=300&page=0&size=10&sort=precio,desc")
    public PaginaResponse<ProductoResponse> listar(
            @Parameter(description = "Texto contenido en el nombre (sin distinguir mayúsculas)") @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) BigDecimal precioMin,
            @RequestParam(required = false) BigDecimal precioMax,
            @Parameter(description = "Solo productos con stock <= stock mínimo") @RequestParam(required = false) Boolean bajoStock,
            @ParameterObject @PageableDefault(size = 20, sort = "nombre", direction = Sort.Direction.ASC) Pageable pageable) {
        return service.listar(new ProductoFiltro(nombre, categoriaId, precioMin, precioMax, bajoStock), pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un producto")
    public ProductoResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear producto (ADMIN)", description = "Si se indica stockInicial se registra un movimiento de ENTRADA")
    public ProductoResponse crear(@Valid @RequestBody ProductoRequest req, Authentication auth) {
        return service.crear(req, auth.getName());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar producto (ADMIN)", description = "El stock no se modifica aquí: usa /api/movimientos")
    public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest req) {
        return service.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar producto sin movimientos (ADMIN)")
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
