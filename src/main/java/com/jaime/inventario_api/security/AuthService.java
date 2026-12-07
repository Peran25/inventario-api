package com.jaime.inventario_api.security;

import com.jaime.inventario_api.dto.LoginRequest;
import com.jaime.inventario_api.dto.TokenResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    /** Comprueba usuario y contraseña (BCrypt) y devuelve un JWT. Lanza AuthenticationException si fallan. */
    public TokenResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(req.username(), req.password()));
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .toList();
        String token = jwtService.generar(auth.getName(), roles);
        return new TokenResponse(token, "Bearer", jwtService.expiracionSegundos(), auth.getName(),
                roles.isEmpty() ? null : roles.getFirst());
    }
}
