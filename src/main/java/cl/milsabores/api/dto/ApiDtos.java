package cl.milsabores.api.dto;

import cl.milsabores.api.model.OrderStatus;
import cl.milsabores.api.model.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 80) String name,
            @NotBlank @Size(max = 80) String lastname,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Pattern(regexp = "^(\\+?56)?\\s?9\\d{8}$", message = "Ingresa un teléfono chileno válido.") @Size(max = 30) String phone,
            @NotNull @Past LocalDate birthdate,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record UserResponse(Long id, String name, String lastname, String email, String phone, Role role, boolean enabled) {
    }

    public record CategoryRequest(@NotBlank @Size(max = 80) String name, @Size(max = 300) String description) {
    }

    public record CategoryResponse(Long id, String name, String description) {
    }

    public record ProductRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 500) String description,
            @NotNull @DecimalMin("1") BigDecimal price,
            @NotBlank @Size(max = 500) String image,
            @NotNull Long categoryId,
            @Min(0) int stock,
            boolean active) {
    }

    public record ProductResponse(
            Long id, String name, String description, BigDecimal price, String image,
            Long categoryId, String category, int stock, boolean active) {
    }

    public record OrderLineRequest(@NotNull Long productId, @Min(1) int quantity) {
    }

    public record CreateOrderRequest(
            @NotBlank @Size(max = 250) String shippingAddress,
            @NotBlank @Size(max = 30) String contactPhone,
            @NotEmpty List<@Valid OrderLineRequest> items) {
    }

    public record OrderStatusRequest(@NotNull OrderStatus status) {
    }

    public record OrderItemResponse(Long productId, String productName, String image, int quantity, BigDecimal unitPrice) {
    }

    public record OrderResponse(
            Long id, Long customerId, String customerName, String customerEmail,
            String shippingAddress, String contactPhone, BigDecimal total,
            OrderStatus status, Instant createdAt, List<OrderItemResponse> items) {
    }

    public record UserUpdateRequest(@NotNull Role role, boolean enabled) {
    }

    public record DashboardResponse(long activeProducts, long customers, long orders, BigDecimal monthlySales) {
    }
}
