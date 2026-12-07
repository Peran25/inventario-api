package com.jaime.inventario_api.controller;

import com.jaime.inventario_api.dto.MovimientoRequest;
import com.jaime.inventario_api.dto.MovimientoResponse;
import com.jaime.inventario_api.dto.PaginaResponse;
import com.jaime.inventario_api.service.MovimientoService;
import io.swagger.v3.oas.annotations.Operation;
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

@RestController
@RequestMapping("/api/movimientos")
@RequiredArgsConstructor
@Tag(name = "Movimientos de stock", description = "Entradas, salidas y ajustes de inventario")
public class MovimientoController {

    private final MovimientoService service;

    @GetMapping
    @Operation(summary = "Historial de movimientos (opcionalmente de un producto)")
    public PaginaResponse<MovimientoResponse> listar(
            @RequestParam(required = false) Long productoId,
            @ParameterObject @PageableDefault(size = 20, sort = "fecha", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.listar(productoId, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un movimiento",
            description = "ENTRADA suma, SALIDA resta (409 si no hay stock suficiente) y AJUSTE fija el stock a la cantidad indicada")
    public MovimientoResponse registrar(@Valid @RequestBody MovimientoRequest req, Authentication auth) {
        return service.registrar(req, auth.getName());
    }
}
