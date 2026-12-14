package cl.milsabores.api.service;

import cl.milsabores.api.dto.ApiDtos.CategoryRequest;
import cl.milsabores.api.dto.ApiDtos.CategoryResponse;
import cl.milsabores.api.dto.ApiDtos.CreateOrderRequest;
import cl.milsabores.api.dto.ApiDtos.DashboardResponse;
import cl.milsabores.api.dto.ApiDtos.OrderItemResponse;
import cl.milsabores.api.dto.ApiDtos.OrderResponse;
import cl.milsabores.api.dto.ApiDtos.ProductRequest;
import cl.milsabores.api.dto.ApiDtos.ProductResponse;
import cl.milsabores.api.dto.ApiDtos.UserResponse;
import cl.milsabores.api.dto.ApiDtos.UserUpdateRequest;
import cl.milsabores.api.exception.ApiException;
import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.model.Category;
import cl.milsabores.api.model.CustomerOrder;
import cl.milsabores.api.model.OrderItem;
import cl.milsabores.api.model.OrderStatus;
import cl.milsabores.api.model.Product;
import cl.milsabores.api.model.Role;
import cl.milsabores.api.repository.CategoryRepository;
import cl.milsabores.api.repository.OrderRepository;
import cl.milsabores.api.repository.ProductRepository;
import cl.milsabores.api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class StoreService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Santiago");

    private final UserRepository users;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final OrderRepository orders;

    public StoreService(UserRepository users, CategoryRepository categories, ProductRepository products, OrderRepository orders) {
        this.users = users;
        this.categories = categories;
        this.products = products;
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categories.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        if (categories.existsByNameIgnoreCase(request.name().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre.");
        }
        return toResponse(categories.save(new Category(request.name().trim(), request.description())));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = findCategory(id);
        if (!category.getName().equalsIgnoreCase(request.name().trim()) && categories.existsByNameIgnoreCase(request.name().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre.");
        }
        category.update(request.name().trim(), request.description());
        return toResponse(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (products.existsByCategoryId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "No se puede eliminar una categoría que contiene productos.");
        }
        categories.delete(findCategory(id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts(boolean includeInactive) {
        List<Product> result = includeInactive ? products.findAll() : products.findByActiveTrueOrderByIdAsc();
        return result.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        Product product = findProduct(id);
        if (!product.isActive()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No se encontró el producto.");
        }
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public ProductResponse getAdminProduct(Long id) {
        return toResponse(findProduct(id));
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        String code = validateProductCode(request.code(), null);

        Product product = new Product(
                request.name().trim(),
                optionalText(request.description()),
                request.price(),
                optionalText(request.image()),
                findCategory(request.categoryId()),
                request.stock(),
                request.active()
        );

        product.updateInventory(code, request.criticalStock());
        product.setDiscountPercent(request.discountPercent());

        return toResponse(products.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findProduct(id);
        String code = validateProductCode(request.code(), id);

        product.update(
                request.name().trim(),
                optionalText(request.description()),
                request.price(),
                optionalText(request.image()),
                findCategory(request.categoryId()),
                request.stock(),
                request.active()
        );

        product.updateInventory(code, request.criticalStock());
        product.setDiscountPercent(request.discountPercent());

        return toResponse(product);
    }

    @Transactional
    public void archiveProduct(Long id) {
        Product product = findProduct(id);

        product.update(
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getImage(),
                product.getCategory(),
                product.getStock(),
                false
        );
    }

    private String optionalText(String value) {
        return value == null ? "" : value.trim();
    }

    private String validateProductCode(String value, Long id) {
        String code = value.trim().toUpperCase(java.util.Locale.ROOT);

        if (code.length() < 3 || code.length() > 50) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "El codigo debe tener entre 3 y 50 caracteres."
            );
        }

        if (!code.matches("[A-Z0-9_-]+")) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "El codigo solo admite letras, numeros, guiones y guion bajo."
            );
        }

        products.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Ya existe un producto con ese codigo."
                );
            }
        });

        return code;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return users.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request, String actorEmail) {
        AppUser user = findUser(id);
        boolean removingActiveAdmin = user.getRole() == Role.ADMIN
                && (request.role() != Role.ADMIN || !request.enabled())
                && users.countByRoleAndEnabledTrue(Role.ADMIN) <= 1;
        if (removingActiveAdmin) {
            throw new ApiException(HttpStatus.CONFLICT, "Debe existir al menos un administrador activo.");
        }
        if (user.getEmail().equalsIgnoreCase(actorEmail) && (request.role() != Role.ADMIN || !request.enabled())) {
            throw new ApiException(HttpStatus.CONFLICT, "No puedes desactivar ni cambiar el rol de tu propia cuenta.");
        }
        user.setRole(request.role());
        user.setEnabled(request.enabled());
        return toResponse(user);
    }

    @Transactional
    public void disableUser(Long id, String actorEmail) {
        AppUser user = findUser(id);
        if (user.getEmail().equalsIgnoreCase(actorEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "No puedes desactivar tu propia cuenta.");
        }
        if (user.getRole() == Role.ADMIN && users.countByRoleAndEnabledTrue(Role.ADMIN) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "Debe existir al menos un administrador activo.");
        }
        user.setEnabled(false);
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, AppUser customer) {
        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> orderItems = new java.util.ArrayList<>();
        for (var line : request.items()) {
            Product product = findProduct(line.productId());
            if (!product.isActive()) {
                throw new ApiException(HttpStatus.CONFLICT, "El producto " + product.getName() + " ya no está disponible.");
            }
            if (product.getStock() < line.quantity()) {
                throw new ApiException(HttpStatus.CONFLICT, "Stock insuficiente para " + product.getName() + ".");
            }
            product.setStock(product.getStock() - line.quantity());
            total = total.add(product.getFinalPrice().multiply(BigDecimal.valueOf(line.quantity())));
            orderItems.add(new OrderItem(product, line.quantity(), product.getFinalPrice()));
        }
        CustomerOrder order = new CustomerOrder(customer, request.shippingAddress().trim(), request.contactPhone().trim(), total);
        for (OrderItem item : orderItems) {
            order.addItem(item);
        }
        CustomerOrder saved = orders.save(order);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listOrdersFor(AppUser customer) {
        return orders.findByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listAllOrders() {
        return orders.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        CustomerOrder order = orders.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No se encontró el pedido."));
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, OrderStatus status) {
        CustomerOrder order = orders.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No se encontró el pedido."));
        if (order.getStatus() == OrderStatus.AWAITING_PAYMENT ||
            status == OrderStatus.AWAITING_PAYMENT) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "El estado del pago debe gestionarse mediante Webpay."
            );
        }

        if (order.getStatus() == OrderStatus.CANCELLED &&
            status != OrderStatus.CANCELLED) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "No se puede reactivar un pedido cancelado."
            );
        }

        if (order.getStatus() == status) {
            return toResponse(order);
        }
        if (status == OrderStatus.CANCELLED) {
            order.getItems().forEach(item -> item.getProduct().setStock(item.getProduct().getStock() + item.getQuantity()));
        } else if (order.getStatus() == OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {
                Product product = item.getProduct();
                if (!product.isActive() || product.getStock() < item.getQuantity()) {
                    throw new ApiException(HttpStatus.CONFLICT, "No hay stock suficiente para reactivar este pedido.");
                }
            }
            order.getItems().forEach(item -> item.getProduct().setStock(item.getProduct().getStock() - item.getQuantity()));
        }
        order.setStatus(status);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        Instant monthStart = LocalDate.now(BUSINESS_ZONE)
                .withDayOfMonth(1)
                .atStartOfDay(BUSINESS_ZONE)
                .toInstant();
        BigDecimal sales = orders.findAllByOrderByCreatedAtDesc().stream()
                .filter(order -> !order.getCreatedAt().isBefore(monthStart))
                .filter(order -> order.getStatus() != OrderStatus.CANCELLED)
                .filter(order -> order.getStatus() != OrderStatus.AWAITING_PAYMENT)
                .map(CustomerOrder::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DashboardResponse(products.countByActiveTrue(), users.count(), orders.count(), sales);
    }

    private Category findCategory(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No se encontró la categoría."));
    }

    private Product findProduct(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No se encontró el producto."));
    }

    private AppUser findUser(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No se encontró el usuario."));
    }

    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getCode(),
                product.getName(),
                product.getDescription(),
                product.getFinalPrice(),
                product.getImage(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getStock(),
                product.getCriticalStock(),
                product.isLowStock(),
                product.getPrice(),
                product.getDiscountPercent(),
                product.isActive()
        );
    }

    private UserResponse toResponse(AppUser user) {
        return new UserResponse(user.getId(), user.getName(), user.getLastname(), user.getEmail(), user.getPhone(), user.getRole(), user.isEnabled());
    }

    private OrderResponse toResponse(CustomerOrder order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProduct().getId(), item.getProduct().getName(), item.getProduct().getImage(),
                        item.getQuantity(), item.getUnitPrice()))
                .toList();
        return new OrderResponse(
                order.getId(), order.getCustomer().getId(),
                order.getCustomer().getName() + " " + order.getCustomer().getLastname(),
                order.getCustomer().getEmail(), order.getShippingAddress(), order.getContactPhone(),
                order.getTotal(), order.getStatus(), order.getCreatedAt(), items);
    }
}
