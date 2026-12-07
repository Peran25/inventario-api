package com.jaime.inventario_api.controller;

import com.jaime.inventario_api.dto.UsuarioResponse;
import com.jaime.inventario_api.model.Rol;
import com.jaime.inventario_api.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios (ADMIN)", description = "Gestión de usuarios y roles")
public class UsuarioController {

    private final UsuarioService service;

    @GetMapping
    @Operation(summary = "Listar usuarios")
    public List<UsuarioResponse> listar() {
        return service.listar();
    }

    @PatchMapping("/{id}/rol")
    @Operation(summary = "Cambiar el rol de un usuario")
    public UsuarioResponse cambiarRol(@PathVariable Long id, @RequestParam Rol rol) {
        return service.cambiarRol(id, rol);
    }

    @PatchMapping("/{id}/activo")
    @Operation(summary = "Activar o desactivar un usuario")
    public UsuarioResponse cambiarActivo(@PathVariable Long id, @RequestParam boolean activo) {
        return service.cambiarActivo(id, activo);
    }
}
