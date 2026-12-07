package com.jaime.inventario_api.controller;

import com.jaime.inventario_api.dto.LoginRequest;
import com.jaime.inventario_api.dto.RegistroRequest;
import com.jaime.inventario_api.dto.TokenResponse;
import com.jaime.inventario_api.dto.UsuarioResponse;
import com.jaime.inventario_api.security.AuthService;
import com.jaime.inventario_api.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Registro, login y datos del usuario actual")
public class AuthController {

    private final UsuarioService usuarioService;
    private final AuthService authService;

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements // público
    @Operation(summary = "Registrar un usuario nuevo (rol USER)")
    public UsuarioResponse registro(@Valid @RequestBody RegistroRequest req) {
        return usuarioService.registrar(req);
    }

    @PostMapping("/login")
    @SecurityRequirements // público
    @Operation(summary = "Iniciar sesión y obtener un token JWT")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @GetMapping("/yo")
    @Operation(summary = "Datos del usuario autenticado")
    public UsuarioResponse yo(Authentication auth) {
        return usuarioService.obtenerPorUsername(auth.getName());
    }
}
