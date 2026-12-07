package com.jaime.inventario_api.dto;

public record TokenResponse(String token, String tipo, long expiraEnSegundos, String username, String rol) {}
