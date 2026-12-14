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
        @NotBlank @Size(min = 7, max = 9) String run,
        @NotBlank @Size(max = 50) String name,
        @NotBlank @Size(max = 100) String lastname,

        @NotBlank @Email @Size(max = 100)
        @Pattern(
            regexp = "(?i)^[^@\\s]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
            message = "Dominio de correo no permitido."
        )
        String email,

        @NotBlank @Size(max = 30)
        @Pattern(regexp = "^(\\+?56)?\\s?9\\d{8}$")
        String phone,

        @Past LocalDate birthdate,
        @NotBlank @Size(max = 100) String region,
        @NotBlank @Size(max = 100) String comuna,
        @NotBlank @Size(max = 300) String address,
        @NotBlank @Size(min = 4, max = 10) String password
    ) {}

    public record UserResponse(Long id, String name, String lastname, String email, String phone, Role role, boolean enabled) {
    }

    public record CategoryRequest(@NotBlank @Size(max = 80) String name, @Size(max = 300) String description) {
    }

    public record CategoryResponse(Long id, String name, String description) {
    }

    public record ProductRequest(
            @NotBlank @Size(min = 3, max = 50) String code,
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            @NotNull @DecimalMin("0.00")
            @jakarta.validation.constraints.Digits(integer = 8, fraction = 2)
            BigDecimal price,
            @Size(max = 500) String image,
            @NotNull Long categoryId,
            @NotNull @Min(0) Integer stock,
            @Min(0) Integer criticalStock,
            @NotNull Boolean active,
            @Min(0) @jakarta.validation.constraints.Max(90) Integer discountPercent) {
    }

    public record ProductResponse(
            Long id,
            String code,
            String name,
            String description,
            BigDecimal price,
            String image,
            Long categoryId,
            String category,
            int stock,
            Integer criticalStock,
            boolean lowStock,
            BigDecimal originalPrice,
            int discountPercent,
            boolean active) {
    }

    public record OrderLineRequest(@NotNull Long productId, @Min(1) int quantity) {
    }

    public record CreateOrderRequest(
            @NotBlank @Size(max = 510) String shippingAddress,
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
