package com.example.Dentmarc.service;

import com.example.Dentmarc.api.ApiDtos.OrderResponse;
import com.example.Dentmarc.api.ApiException;
import com.example.Dentmarc.api.ApiMapper;
import com.example.Dentmarc.models.*;
import com.example.Dentmarc.models.enums.EstadoPedido;
import com.example.Dentmarc.models.enums.TipoMovimiento;
import com.example.Dentmarc.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderApiService {
    private final PedidoRepository pedidoRepository;
    private final ApiCartItemRepository cartItemRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final MovimientoRepository movimientoRepository;
    private final ProductoService productoService;
    private final ApiMapper apiMapper;

    public OrderApiService(PedidoRepository pedidoRepository, ApiCartItemRepository cartItemRepository, UsuarioRepository usuarioRepository, ProductoRepository productoRepository, MovimientoRepository movimientoRepository, ProductoService productoService, ApiMapper apiMapper) {
        this.pedidoRepository = pedidoRepository;
        this.cartItemRepository = cartItemRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.productoService = productoService;
        this.apiMapper = apiMapper;
    }

    @Transactional
    public OrderResponse checkout(String email) {
        Usuario usuario = findUser(email);
        List<ApiCartItem> cartItems = cartItemRepository.findAllByUsuario_IdOrderByIdAsc(usuario.getId());
        if (cartItems.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El carrito está vacío.");
        }
        LocalDateTime ahora = LocalDateTime.now();
        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setFecha(ahora);
        pedido.setEstadoPedido(EstadoPedido.PROCESANDO);

        double total = 0.0;

        for (ApiCartItem item : cartItems) {
            Producto producto = item.getProducto();
            if (!producto.getCategoria().isActiva() || item.getCantidad() > producto.getCantidad()) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Stock insuficiente para el producto: " + producto.getNombre());
            }
            int nuevoStock = producto.getCantidad() - item.getCantidad();
            producto.setCantidad(nuevoStock);
            producto.setEstadoProducto(productoService.calcularEstado(nuevoStock));
            productoRepository.save(producto);
            Movimiento movimiento = new Movimiento();
            movimiento.setProducto(producto);
            movimiento.setTipo(TipoMovimiento.SALIDA);
            movimiento.setCantidad(-item.getCantidad());
            movimiento.setFecha(ahora);
            movimientoRepository.save(movimiento);
            DetallePedido detalle = new DetallePedido();
            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecioUnitario(producto.getPrecio());
            pedido.getDetalles().add(detalle);
            total += producto.getPrecio() * item.getCantidad();
        }
        pedido.setTotal(total);
        Pedido pedidoGuardado = pedidoRepository.save(pedido);
        cartItemRepository.deleteAll(cartItems);
        return apiMapper.toOrderResponse(pedidoGuardado);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrderHistory(String email) {
        Usuario usuario = findUser(email);
        return pedidoRepository.findAllByUsuario_IdOrderByFechaDesc(usuario.getId())
                .stream()
                .map(apiMapper::toOrderResponse)
                .toList();
    }

    private Usuario findUser(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No se encontró la cuenta."));
    }
}