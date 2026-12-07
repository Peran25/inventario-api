package com.jaime.inventario_api.service;

import com.jaime.inventario_api.dto.CategoriaRequest;
import com.jaime.inventario_api.dto.CategoriaResponse;
import com.jaime.inventario_api.exception.ConflictoException;
import com.jaime.inventario_api.exception.RecursoNoEncontradoException;
import com.jaime.inventario_api.model.Categoria;
import com.jaime.inventario_api.repository.CategoriaRepository;
import com.jaime.inventario_api.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAll(Sort.by("nombre")).stream().map(CategoriaResponse::de).toList();
    }

    public CategoriaResponse obtener(Long id) {
        return CategoriaResponse.de(buscar(id));
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest req) {
        String nombre = req.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe una categoría con el nombre '" + nombre + "'");
        }
        Categoria c = new Categoria();
        c.setNombre(nombre);
        return CategoriaResponse.de(categoriaRepository.save(c));
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest req) {
        Categoria c = buscar(id);
        String nombre = req.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictoException("Ya existe una categoría con el nombre '" + nombre + "'");
        }
        c.setNombre(nombre);
        return CategoriaResponse.de(c);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria c = buscar(id);
        if (productoRepository.existsByCategoriaId(id)) {
            throw new ConflictoException("No se puede eliminar la categoría: tiene productos asociados");
        }
        categoriaRepository.delete(c);
    }

    Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría", id));
    }
}
