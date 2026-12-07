package com.jaime.inventario_api.service;

import com.jaime.inventario_api.dto.MovimientoRequest;
import com.jaime.inventario_api.exception.ConflictoException;
import com.jaime.inventario_api.exception.RecursoNoEncontradoException;
import com.jaime.inventario_api.model.*;
import com.jaime.inventario_api.repository.MovimientoStockRepository;
import com.jaime.inventario_api.repository.ProductoRepository;
import com.jaime.inventario_api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovimientoServiceTest {

    @Mock MovimientoStockRepository movimientoRepository;
    @Mock ProductoRepository productoRepository;
    @Mock UsuarioRepository usuarioRepository;
    @InjectMocks MovimientoService service;

    private Producto producto;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(1L);
        producto.setSku("SKU-1");
        producto.setStock(10);

        Usuario usuario = new Usuario();
        usuario.setUsername("ana");

        lenient().when(productoRepository.findByIdParaActualizar(1L)).thenReturn(Optional.of(producto));
        lenient().when(usuarioRepository.findByUsername("ana")).thenReturn(Optional.of(usuario));
        lenient().when(movimientoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void entradaSumaStock() {
        service.registrar(new MovimientoRequest(1L, TipoMovimiento.ENTRADA, 5, null), "ana");
        assertThat(producto.getStock()).isEqualTo(15);
    }

    @Test
    void salidaRestaStock() {
        service.registrar(new MovimientoRequest(1L, TipoMovimiento.SALIDA, 4, "Pedido"), "ana");
        assertThat(producto.getStock()).isEqualTo(6);
    }

    @Test
    void salidaSinStockSuficienteFallaYNoGuarda() {
        assertThatThrownBy(() -> service.registrar(new MovimientoRequest(1L, TipoMovimiento.SALIDA, 11, null), "ana"))
                .isInstanceOf(ConflictoException.class)
                .hasMessageContaining("Stock insuficiente");
        assertThat(producto.getStock()).isEqualTo(10);
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void ajusteFijaElStock() {
        service.registrar(new MovimientoRequest(1L, TipoMovimiento.AJUSTE, 0, "Recuento"), "ana");
        assertThat(producto.getStock()).isZero();
    }

    @Test
    void entradaConCantidadCeroNoSePermite() {
        assertThatThrownBy(() -> service.registrar(new MovimientoRequest(1L, TipoMovimiento.ENTRADA, 0, null), "ana"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void productoInexistenteDevuelveNoEncontrado() {
        when(productoRepository.findByIdParaActualizar(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.registrar(new MovimientoRequest(99L, TipoMovimiento.ENTRADA, 1, null), "ana"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
