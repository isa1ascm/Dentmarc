package com.example.Dentmarc.api;

import com.example.Dentmarc.models.enums.EstadoProducto;
import com.example.Dentmarc.models.enums.EstadoPedido;
import com.example.Dentmarc.models.enums.TipoPractica;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(max = 72) String contrasenia) {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 80) String nombre,
            @NotBlank @Size(min = 2, max = 100) String apellidos,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Pattern(regexp = "[0-9 ]{10,14}") String telefono,
            @NotNull TipoPractica tipoPractica,
            @NotBlank @Size(max = 72) @Pattern (regexp = "(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}",
                    message = "Debe incluir 8 caracteres, una mayúscula, un número y un carácter especial")
            String contrasenia) {
    }

    public record UserResponse(Long id, String nombre, String apellidos, String email,
                               String telefono, TipoPractica tipoPractica) {
    }

    public record AccountUpdateRequest(
            @NotBlank @Size(min = 3, max = 80) String nombre,
            @NotBlank @Size(min = 2, max = 100) String apellidos,
            @NotBlank @Pattern(regexp = "[0-9 ]{10,14}") String telefono,
            @NotNull TipoPractica tipoPractica) {
    }

    public record AuthResponse(String token, String tipo, long expiraEnSegundos, UserResponse usuario) {
    }

    public record CategoryResponse(Long id, String nombre, String icono, long cantidadProductos) {
    }

    public record ProductResponse(Long id, String nombre, String marca, String sku, double precio,
                                  int cantidadDisponible, EstadoProducto estado, CategorySummary categoria) {
    }

    public record CategorySummary(Long id, String nombre) {
    }

    public record CartItemRequest(@NotNull @Positive Long productId, @NotNull @Positive @Max(1000) Integer cantidad) {
    }

    public record CartQuantityRequest(@NotNull @Positive @Max(1000) Integer cantidad) {
    }

    public record CartItemResponse(ProductResponse producto, int cantidad, double precioUnitario, double total) {
    }

    public record CartResponse(List<CartItemResponse> items, int cantidadProductos, double subtotal) {
    }

    public record OrderRequest(@NotBlank @Size(max = 500) String direccionEntrega) {
    }

    public record OrderItemResponse(Long productoId, String nombreProducto, String sku, int cantidad,
                                    BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    public record OrderResponse(Long id, LocalDateTime fecha, EstadoPedido estado, String direccionEntrega,
                                BigDecimal total, List<OrderItemResponse> items) {
    }

    public record FieldError(String campo, String mensaje) {
    }

    public record ErrorResponse(String timestamp, int status, String error, String message,
                                String path, List<FieldError> fieldErrors) {
    }

    public record OrderItemResponse(Long productId, String nombre, String sku, int cantidad,
                                    double precioUnitario, double subtotal
    ) {}

    public record OrderResponse(Long id, LocalDateTime fecha, String estado, double total,
                                List<OrderItemResponse> items
    ) {}
}
