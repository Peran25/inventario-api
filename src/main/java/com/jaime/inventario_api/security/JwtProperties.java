package com.jaime.inventario_api.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del JWT (app.jwt.*).
 * @param secreto clave HMAC de al menos 32 caracteres; en producción se pasa por la variable JWT_SECRET
 * @param expiracionMinutos validez del token
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secreto, long expiracionMinutos) {

    public JwtProperties {
        if (secreto == null || secreto.length() < 32) {
            throw new IllegalArgumentException("app.jwt.secreto debe tener al menos 32 caracteres");
        }
        if (expiracionMinutos <= 0) {
            expiracionMinutos = 60;
        }
    }
}
