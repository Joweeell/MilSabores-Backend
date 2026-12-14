package cl.milsabores.api.controller;

import cl.milsabores.api.dto.ApiDtos.CategoryRequest;
import cl.milsabores.api.dto.ApiDtos.CategoryResponse;
import cl.milsabores.api.dto.ApiDtos.CreateOrderRequest;
import cl.milsabores.api.dto.ApiDtos.OrderResponse;
import cl.milsabores.api.dto.ApiDtos.OrderStatusRequest;
import cl.milsabores.api.dto.ApiDtos.ProductRequest;
import cl.milsabores.api.dto.ApiDtos.ProductResponse;
import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class StoreController {
    private final StoreService store;

    public StoreController(StoreService store) {
        this.store = store;
    }

    @GetMapping("/api/categories")
    public List<CategoryResponse> categories() {
        return store.listCategories();
    }

    @GetMapping("/api/products")
    public List<ProductResponse> products() {
        return store.listProducts(false);
    }

    @GetMapping("/api/products/offers")
    public List<ProductResponse> offers() {
        return store.listProducts(false).stream()
                .filter(product -> product.discountPercent() > 0)
                .toList();
    }

    @GetMapping("/api/products/{id}")
    public ProductResponse product(@PathVariable Long id) {
        return store.getProduct(id);
    }

    @GetMapping("/api/admin/products")
    public List<ProductResponse> allProducts() {
        return store.listProducts(true);
    }

    @GetMapping("/api/admin/products/{id}")
    public ProductResponse adminProduct(@PathVariable Long id) {
        return store.getAdminProduct(id);
    }

    @PostMapping("/api/admin/products")
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest request) {
        return store.createProduct(request);
    }

    @PutMapping("/api/admin/products/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return store.updateProduct(id, request);
    }

    @DeleteMapping("/api/admin/products/{id}")
    public void archiveProduct(@PathVariable Long id) {
        store.archiveProduct(id);
    }

    @PostMapping("/api/admin/categories")
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        return store.createCategory(request);
    }

    @PutMapping("/api/admin/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return store.updateCategory(id, request);
    }

    @DeleteMapping("/api/admin/categories/{id}")
    public void deleteCategory(@PathVariable Long id) {
        store.deleteCategory(id);
    }

    @PostMapping("/api/orders")
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request, @AuthenticationPrincipal AppUser customer) {
        return store.createOrder(request, customer);
    }

    @GetMapping("/api/orders")
    public List<OrderResponse> customerOrders(@AuthenticationPrincipal AppUser customer) {
        return store.listOrdersFor(customer);
    }

    @GetMapping("/api/admin/orders")
    public List<OrderResponse> allOrders() {
        return store.listAllOrders();
    }

    @GetMapping("/api/seller/products")
    public List<ProductResponse> sellerProducts() {
        return store.listProducts(false);
    }

    @GetMapping("/api/seller/products/{id}")
    public ProductResponse sellerProduct(@PathVariable Long id) {
        return store.getProduct(id);
    }

    @GetMapping("/api/seller/orders")
    public List<OrderResponse> sellerOrders() {
        return store.listAllOrders();
    }

    @GetMapping("/api/seller/orders/{id}")
    public OrderResponse sellerOrder(@PathVariable Long id) {
        return store.getOrder(id);
    }

    @PutMapping("/api/admin/orders/{id}/status")
    public OrderResponse updateOrderStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest request) {
        return store.updateOrderStatus(id, request.status());
    }
}
