package com.example.Dentmarc.api;

import com.example.Dentmarc.api.ApiDtos.OrderResponse;
import com.example.Dentmarc.service.OrderApiService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderApiController {
    private final OrderApiService orderApiService;

    public OrderApiController(OrderApiService orderApiService) {
        this.orderApiService = orderApiService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(Authentication authentication) {
        return orderApiService.checkout(authentication.getName());
    }

    @GetMapping
    public List<OrderResponse> getOrders(Authentication authentication) {
        return orderApiService.getOrderHistory(authentication.getName());
    }
}