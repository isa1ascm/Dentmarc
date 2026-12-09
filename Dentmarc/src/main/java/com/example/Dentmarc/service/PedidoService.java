package com.example.Dentmarc.service;

import com.example.Dentmarc.api.ApiDtos.OrderItemResponse;
import com.example.Dentmarc.api.ApiDtos.OrderResponse;
import com.example.Dentmarc.api.ApiException;
import com.example.Dentmarc.models.ApiCartItem;
import com.example.Dentmarc.models.DetallePedido;
import com.example.Dentmarc.models.Movimiento;
import com.example.Dentmarc.models.Pedido;
import com.example.Dentmarc.models.Producto;
import com.example.Dentmarc.models.Usuario;
import com.example.Dentmarc.models.enums.EstadoPedido;
import com.example.Dentmarc.models.enums.TipoMovimiento;
import com.example.Dentmarc.repository.ApiCartItemRepository;
import com.example.Dentmarc.repository.MovimientoRepository;
import com.example.Dentmarc.repository.PedidoRepository;
import com.example.Dentmarc.repository.ProductoRepository;
import com.example.Dentmarc.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PedidoService {
    private final PedidoRepository pedidoRepository;
    private final ApiCartItemRepository cartItemRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final MovimientoRepository movimientoRepository;
    private final ProductoService productoService;

    public PedidoService(PedidoRepository pedidoRepository, ApiCartItemRepository cartItemRepository,
                         UsuarioRepository usuarioRepository, ProductoRepository productoRepository,
                         MovimientoRepository movimientoRepository, ProductoService productoService) {
        this.pedidoRepository = pedidoRepository;
        this.cartItemRepository = cartItemRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.productoService = productoService;
    }

    @Transactional
    public OrderResponse create(String email, String direccionEntrega) {
        Usuario usuario = findUser(email);
        List<ApiCartItem> cartItems = cartItemRepository.findAllByUsuario_IdOrderByIdAsc(usuario.getId());
        if (cartItems.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "No puedes crear un pedido con el carrito vacío.");
        }

        Map<Long, Producto> productos = lockProducts(cartItems);
        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setFecha(LocalDateTime.now());
        pedido.setEstado(EstadoPedido.RECIBIDO);
        pedido.setDireccionEntrega(direccionEntrega.trim());

        BigDecimal total = BigDecimal.ZERO;
        for (ApiCartItem cartItem : cartItems) {
            Producto producto = productos.get(cartItem.getProducto().getId());
            if (!producto.getCategoria().isActiva() || cartItem.getCantidad() > producto.getCantidad()) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "El inventario cambió para " + producto.getNombre() + ". Actualiza tu carrito.");
            }

            BigDecimal precio = BigDecimal.valueOf(producto.getPrecio()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(cartItem.getCantidad()));
            DetallePedido detalle = new DetallePedido();
            detalle.setProductoId(producto.getId());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setSku(producto.getSKU());
            detalle.setCantidad(cartItem.getCantidad());
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(subtotal);
            pedido.addItem(detalle);
            total = total.add(subtotal);

            producto.setCantidad(producto.getCantidad() - cartItem.getCantidad());
            producto.setEstadoProducto(productoService.calcularEstado(producto.getCantidad()));
            productoRepository.save(producto);

            Movimiento movimiento = new Movimiento();
            movimiento.setProducto(producto);
            movimiento.setTipo(TipoMovimiento.SALIDA);
            movimiento.setCantidad(-cartItem.getCantidad());
            movimiento.setFecha(pedido.getFecha());
            movimientoRepository.save(movimiento);
        }

        pedido.setTotal(total);
        Pedido saved = pedidoRepository.save(pedido);
        cartItemRepository.deleteAll(cartItems);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(String email) {
        Usuario usuario = findUser(email);
        return pedidoRepository.findAllByUsuario_IdOrderByFechaDesc(usuario.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(String email, Long orderId) {
        Usuario usuario = findUser(email);
        Pedido pedido = pedidoRepository.findByIdAndUsuario_Id(orderId, usuario.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No se encontró el pedido."));
        return toResponse(pedido);
    }

    private Map<Long, Producto> lockProducts(List<ApiCartItem> cartItems) {
        Map<Long, Producto> productos = new HashMap<>();
        List<Long> productIds = cartItems.stream()
                .map(item -> item.getProducto().getId())
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
        for (Long productId : productIds) {
            Producto producto = productoRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                            "Un producto del carrito ya no está disponible."));
            productos.put(productId, producto);
        }
        return productos;
    }

    private Usuario findUser(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No se encontró la cuenta."));
    }

    private OrderResponse toResponse(Pedido pedido) {
        List<OrderItemResponse> items = pedido.getItems().stream()
                .map(item -> new OrderItemResponse(item.getProductoId(), item.getNombreProducto(), item.getSku(),
                        item.getCantidad(), item.getPrecioUnitario(), item.getSubtotal()))
                .toList();
        return new OrderResponse(pedido.getId(), pedido.getFecha(), pedido.getEstado(),
                pedido.getDireccionEntrega(), pedido.getTotal(), items);
    }
}
