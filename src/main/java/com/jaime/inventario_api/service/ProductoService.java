package com.jaime.inventario_api.service;

import com.jaime.inventario_api.dto.*;
import com.jaime.inventario_api.exception.ConflictoException;
import com.jaime.inventario_api.exception.RecursoNoEncontradoException;
import com.jaime.inventario_api.model.Producto;
import com.jaime.inventario_api.model.TipoMovimiento;
import com.jaime.inventario_api.repository.MovimientoStockRepository;
import com.jaime.inventario_api.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductoService {

    private static final int STOCK_MINIMO_POR_DEFECTO = 5;

    private final ProductoRepository productoRepository;
    private final MovimientoStockRepository movimientoRepository;
    private final CategoriaService categoriaService;
    private final MovimientoService movimientoService;

    public PaginaResponse<ProductoResponse> listar(ProductoFiltro filtro, Pageable pageable) {
        if (filtro.precioMin() != null && filtro.precioMax() != null
                && filtro.precioMin().compareTo(filtro.precioMax()) > 0) {
            throw new IllegalArgumentException("precioMin no puede ser mayor que precioMax");
        }
        return PaginaResponse.de(
                productoRepository.findAll(ProductoSpecifications.conFiltro(filtro), pageable),
                ProductoResponse::de);
    }

    public ProductoResponse obtener(Long id) {
        return ProductoResponse.de(productoRepository.findConCategoria(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id)));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest req, String username) {
        String sku = req.sku().trim().toUpperCase();
        if (productoRepository.existsBySku(sku)) {
            throw new ConflictoException("Ya existe un producto con SKU '" + sku + "'");
        }
        Producto p = new Producto();
        p.setSku(sku);
        aplicar(p, req);
        p = productoRepository.save(p);

        // El stock inicial queda registrado como un movimiento de ENTRADA (trazabilidad completa).
        if (req.stockInicial() != null && req.stockInicial() > 0) {
            movimientoService.registrar(
                    new MovimientoRequest(p.getId(), TipoMovimiento.ENTRADA, req.stockInicial(), "Stock inicial"),
                    username);
        }
        return ProductoResponse.de(p);
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest req) {
        Producto p = productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
        String sku = req.sku().trim().toUpperCase();
        if (productoRepository.existsBySkuAndIdNot(sku, id)) {
            throw new ConflictoException("Ya existe otro producto con SKU '" + sku + "'");
        }
        p.setSku(sku);
        aplicar(p, req);
        return ProductoResponse.de(p);
    }

    @Transactional
    public void eliminar(Long id) {
        Producto p = productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
        if (movimientoRepository.existsByProductoId(id)) {
            throw new ConflictoException(
                    "No se puede eliminar el producto: tiene movimientos de stock registrados");
        }
        productoRepository.delete(p);
    }

    private void aplicar(Producto p, ProductoRequest req) {
        p.setNombre(req.nombre().trim());
        p.setDescripcion(req.descripcion());
        p.setPrecio(req.precio());
        p.setStockMinimo(req.stockMinimo() != null ? req.stockMinimo() : STOCK_MINIMO_POR_DEFECTO);
        p.setCategoria(categoriaService.buscar(req.categoriaId()));
    }
}
