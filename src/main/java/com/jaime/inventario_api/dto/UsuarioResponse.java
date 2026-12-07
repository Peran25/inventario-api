package com.jaime.inventario_api.dto;

import com.jaime.inventario_api.model.Rol;
import com.jaime.inventario_api.model.Usuario;

import java.time.LocalDateTime;

public record UsuarioResponse(Long id, String username, String email, Rol rol, boolean activo, LocalDateTime creadoEn) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getUsername(), u.getEmail(), u.getRol(), u.isActivo(), u.getCreadoEn());
    }
}
