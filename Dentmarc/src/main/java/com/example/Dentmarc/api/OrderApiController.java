package com.example.Dentmarc.api;

import com.example.Dentmarc.api.ApiDtos.OrderRequest;
import com.example.Dentmarc.api.ApiDtos.OrderResponse;
import com.example.Dentmarc.service.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderApiController {
    private final PedidoService pedidoService;

    public OrderApiController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(Authentication authentication,
                                                @Valid @RequestBody OrderRequest request) {
        OrderResponse order = pedidoService.create(authentication.getName(), request.direccionEntrega());
        return ResponseEntity.created(URI.create("/api/v1/orders/" + order.id())).body(order);
    }

    @GetMapping
    public List<OrderResponse> list(Authentication authentication) {
        return pedidoService.list(authentication.getName());
    }

    @GetMapping("/{id}")
    public OrderResponse get(Authentication authentication, @PathVariable Long id) {
        return pedidoService.get(authentication.getName(), id);
    }
}
