package com.jaime.inventario_api.service;

import com.jaime.inventario_api.dto.MovimientoRequest;
import com.jaime.inventario_api.dto.MovimientoResponse;
import com.jaime.inventario_api.dto.PaginaResponse;
import com.jaime.inventario_api.exception.ConflictoException;
import com.jaime.inventario_api.exception.RecursoNoEncontradoException;
import com.jaime.inventario_api.model.MovimientoStock;
import com.jaime.inventario_api.model.Producto;
import com.jaime.inventario_api.model.Usuario;
import com.jaime.inventario_api.repository.MovimientoStockRepository;
import com.jaime.inventario_api.repository.ProductoRepository;
import com.jaime.inventario_api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MovimientoService {

    private final MovimientoStockRepository movimientoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public PaginaResponse<MovimientoResponse> listar(Long productoId, Pageable pageable) {
        var pagina = productoId != null
                ? movimientoRepository.findByProductoId(productoId, pageable)
                : movimientoRepository.findAll(pageable);
        return PaginaResponse.de(pagina, MovimientoResponse::de);
    }

    /**
     * Registra un movimiento y actualiza el stock del producto en la misma transacción.
     * La fila del producto se bloquea (SELECT ... FOR UPDATE) para evitar condiciones de carrera.
     */
    @Transactional
    public MovimientoResponse registrar(MovimientoRequest req, String username) {
        Producto producto = productoRepository.findByIdParaActualizar(req.productoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", req.productoId()));
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario", username));

        int cantidad = req.cantidad();
        int nuevoStock = switch (req.tipo()) {
            case ENTRADA -> {
                exigirPositiva(cantidad);
                yield producto.getStock() + cantidad;
            }
            case SALIDA -> {
                exigirPositiva(cantidad);
                if (cantidad > producto.getStock()) {
                    throw new ConflictoException("Stock insuficiente para '" + producto.getSku()
                            + "': disponible " + producto.getStock() + ", solicitado " + cantidad);
                }
                yield producto.getStock() - cantidad;
            }
            case AJUSTE -> cantidad;
        };
        producto.setStock(nuevoStock);

        MovimientoStock m = new MovimientoStock();
        m.setProducto(producto);
        m.setUsuario(usuario);
        m.setTipo(req.tipo());
        m.setCantidad(cantidad);
        m.setMotivo(req.motivo());
        return MovimientoResponse.de(movimientoRepository.save(m));
    }

    private static void exigirPositiva(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de una ENTRADA o SALIDA debe ser mayor que 0");
        }
    }
}
