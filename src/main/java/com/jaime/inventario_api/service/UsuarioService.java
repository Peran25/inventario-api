package com.jaime.inventario_api.service;

import com.jaime.inventario_api.dto.RegistroRequest;
import com.jaime.inventario_api.dto.UsuarioResponse;
import com.jaime.inventario_api.exception.ConflictoException;
import com.jaime.inventario_api.exception.RecursoNoEncontradoException;
import com.jaime.inventario_api.model.Rol;
import com.jaime.inventario_api.model.Usuario;
import com.jaime.inventario_api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    /** Registro público: siempre crea usuarios con rol USER. */
    @Transactional
    public UsuarioResponse registrar(RegistroRequest req) {
        String username = req.username().trim();
        String email = req.email().trim().toLowerCase();
        if (usuarioRepository.existsByUsername(username)) {
            throw new ConflictoException("El nombre de usuario ya está en uso");
        }
        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflictoException("El email ya está registrado");
        }
        Usuario u = new Usuario();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setRol(Rol.USER);
        return UsuarioResponse.de(usuarioRepository.save(u));
    }

    public UsuarioResponse obtenerPorUsername(String username) {
        return UsuarioResponse.de(usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario", username)));
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll(Sort.by("id")).stream().map(UsuarioResponse::de).toList();
    }

    @Transactional
    public UsuarioResponse cambiarRol(Long id, Rol rol) {
        Usuario u = buscar(id);
        u.setRol(rol);
        return UsuarioResponse.de(u);
    }

    @Transactional
    public UsuarioResponse cambiarActivo(Long id, boolean activo) {
        Usuario u = buscar(id);
        u.setActivo(activo);
        return UsuarioResponse.de(u);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario", id));
    }
}
