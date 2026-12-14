package cl.milsabores.api.integration;

import cl.milsabores.api.model.*;
import cl.milsabores.api.repository.*;
import cl.milsabores.api.service.*;
import cl.milsabores.api.dto.ApiDtos.*;
import cl.milsabores.api.dto.ContactRequest;
import cl.milsabores.api.exception.ApiException;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:milsabores_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "app.admin.email=admin-test@duoc.cl",
    "app.admin.password=Test1234",
    "app.admin.name=Administrador Test",
    "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
    "app.jwt.access-token-expiration=900",
    "app.jwt.refresh-token-expiration=604800",
    "app.jwt.secure-cookie=false"
})
@AutoConfigureMockMvc
@Transactional
class StoreIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired CategoryRepository categories;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired ContactMessageRepository messages;
    @Autowired RefreshTokenRepository refreshTokens;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtService jwt;
    @Autowired StoreService store;
    @Autowired ContactService contact;

    private AppUser createUser(Role role) {
        return users.saveAndFlush(new AppUser(
            "Usuario", "Prueba",
            role.name().toLowerCase() + "@gmail.com",
            "+56912345678",
            null,
            encoder.encode("Test1234"),
            role
        ));
    }

    private String bearer(Role role) {
        return "Bearer " + jwt.generateAccessToken(createUser(role));
    }

    private Product createProduct(int stock, int discount) {
        Category category = categories.save(
            new Category("Categoria Test", "Pruebas")
        );

        Product product = new Product(
            "Torta Test", "Descripcion",
            new BigDecimal("18990.00"),
            "", category, stock, true
        );

        product.updateInventory("TEST-001", 5);
        product.setDiscountPercent(discount);

        return products.saveAndFlush(product);
    }

    @Test
    void publicCatalogIsAccessible() throws Exception {
        mvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    void publicCategoriesAreAccessible() throws Exception {
        mvc.perform(get("/api/categories"))
            .andExpect(status().isOk());
    }

    @Test
    void anonymousCannotAccessAdmin() throws Exception {
        mvc.perform(get("/api/admin/dashboard"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotAccessAdmin() throws Exception {
        mvc.perform(get("/api/admin/dashboard")
            .header("Authorization", bearer(Role.CUSTOMER)))
            .andExpect(status().isForbidden());
    }

    @Test
    void sellerCannotAccessAdmin() throws Exception {
        mvc.perform(get("/api/admin/dashboard")
            .header("Authorization", bearer(Role.SELLER)))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessDashboard() throws Exception {
        mvc.perform(get("/api/admin/dashboard")
            .header("Authorization", bearer(Role.ADMIN)))
            .andExpect(status().isOk());
    }

    @Test
    void sellerCanReadProducts() throws Exception {
        mvc.perform(get("/api/seller/products")
            .header("Authorization", bearer(Role.SELLER)))
            .andExpect(status().isOk());
    }

    @Test
    void customerCannotAccessSeller() throws Exception {
        mvc.perform(get("/api/seller/products")
            .header("Authorization", bearer(Role.CUSTOMER)))
            .andExpect(status().isForbidden());
    }

    @Test
    void invalidJwtIsRejected() throws Exception {
        mvc.perform(get("/api/auth/me")
            .header("Authorization", "Bearer invalid-token"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledUserCannotUseJwt() throws Exception {
        AppUser user = createUser(Role.CUSTOMER);
        String token = jwt.generateAccessToken(user);

        user.setEnabled(false);
        users.saveAndFlush(user);

        mvc.perform(get("/api/auth/me")
            .header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void loginReturnsJwtAndRefreshCookie() throws Exception {
        createUser(Role.CUSTOMER);

        mvc.perform(post("/api/auth/login")
            .with(csrf())
            .contentType("application/json")
            .content("""
                {
                  "email":"customer@gmail.com",
                  "password":"Test1234"
                }
                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
            .andExpect(cookie().exists("refresh_token"))
            .andExpect(cookie().httpOnly("refresh_token", true));
    }

    @Test
    void incorrectPasswordIsRejected() throws Exception {
        createUser(Role.CUSTOMER);

        mvc.perform(post("/api/auth/login")
            .with(csrf())
            .contentType("application/json")
            .content("""
                {
                  "email":"customer@gmail.com",
                  "password":"incorrecta"
                }
                """))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesTokenAndRejectsOldToken() throws Exception {
        createUser(Role.CUSTOMER);

        var login = mvc.perform(post("/api/auth/login")
            .with(csrf())
            .contentType("application/json")
            .content("""
                {
                  "email":"customer@gmail.com",
                  "password":"Test1234"
                }
                """))
            .andExpect(status().isOk())
            .andReturn();

        Cookie oldCookie = login.getResponse()
            .getCookie("refresh_token");

        assertNotNull(oldCookie);

        var refreshed = mvc.perform(post("/api/auth/refresh")
            .with(csrf())
            .cookie(oldCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();

        Cookie newCookie = refreshed.getResponse()
            .getCookie("refresh_token");

        assertNotNull(newCookie);
        assertNotEquals(oldCookie.getValue(), newCookie.getValue());

        mvc.perform(post("/api/auth/refresh")
            .with(csrf())
            .cookie(oldCookie))
            .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/logout")
            .with(csrf())
            .cookie(newCookie))
            .andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/refresh")
            .with(csrf())
            .cookie(newCookie))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void contactRequiresCsrf() throws Exception {
        mvc.perform(post("/api/contact")
            .contentType("application/json")
            .content("""
                {
                  "name":"Cliente",
                  "email":"cliente@gmail.com",
                  "message":"Consulta sobre una torta"
                }
                """))
            .andExpect(status().isForbidden());
    }

    @Test
    void contactMessageIsPersisted() throws Exception {
        long before = messages.count();

        mvc.perform(post("/api/contact")
            .with(csrf())
            .contentType("application/json")
            .content("""
                {
                  "name":"Cliente",
                  "email":"cliente@gmail.com",
                  "message":"Consulta sobre una torta"
                }
                """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber());

        assertEquals(before + 1, messages.count());
    }

    @Test
    void shortContactMessageIsRejected() throws Exception {
        mvc.perform(post("/api/contact")
            .with(csrf())
            .contentType("application/json")
            .content("""
                {
                  "name":"Cliente",
                  "email":"cliente@gmail.com",
                  "message":"Hola"
                }
                """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanReviewMessage() throws Exception {
        ContactMessage message = contact.create(
            new ContactRequest(
                "Cliente",
                "cliente@gmail.com",
                "Consulta de prueba"
            )
        );

        mvc.perform(put("/api/admin/messages/{id}/review",
                message.getId())
            .with(csrf())
            .header("Authorization", bearer(Role.ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reviewed").value(true));
    }

    @Test
    void sellerCannotReadMessages() throws Exception {
        mvc.perform(get("/api/admin/messages")
            .header("Authorization", bearer(Role.SELLER)))
            .andExpect(status().isForbidden());
    }

    @Test
    void calculatesDiscountAndCriticalStock() {
        Product product = createProduct(3, 20);

        assertEquals(new BigDecimal("15192.00"),
            product.getFinalPrice());

        assertEquals(new BigDecimal("18990.00"),
            product.getPrice());

        assertTrue(product.isLowStock());
    }

    @Test
    void discountedProductAppearsInOffers() throws Exception {
        createProduct(20, 20);

        mvc.perform(get("/api/products/offers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].discountPercent").value(20))
            .andExpect(jsonPath("$[0].price").value(15192));
    }

    @Test
    void orderUsesDiscountAndDecreasesStock() {
        Product product = createProduct(20, 20);
        AppUser customer = createUser(Role.CUSTOMER);

        OrderResponse order = store.createOrder(
            new CreateOrderRequest(
                "Calle Prueba 123",
                "+56912345678",
                List.of(new OrderLineRequest(product.getId(), 2))
            ),
            customer
        );

        assertEquals(new BigDecimal("30384.00"), order.total());
        assertEquals(OrderStatus.PENDING, order.status());
        assertEquals(18, product.getStock());
        assertTrue(orders.findById(order.id()).isPresent());
        assertEquals(1, store.listOrdersFor(customer).size());
    }

    @Test
    void insufficientStockRejectsOrder() {
        Product product = createProduct(1, 0);
        AppUser customer = createUser(Role.CUSTOMER);

        assertThrows(ApiException.class, () ->
            store.createOrder(
                new CreateOrderRequest(
                    "Calle Prueba",
                    "+56912345678",
                    List.of(new OrderLineRequest(product.getId(), 5))
                ),
                customer
            )
        );

        assertEquals(1, product.getStock());
    }

    @Test
    void cancellationRestoresStock() {
        Product product = createProduct(20, 0);
        AppUser customer = createUser(Role.CUSTOMER);

        OrderResponse order = store.createOrder(
            new CreateOrderRequest(
                "Calle Prueba",
                "+56912345678",
                List.of(new OrderLineRequest(product.getId(), 2))
            ),
            customer
        );

        assertEquals(18, product.getStock());

        store.updateOrderStatus(order.id(), OrderStatus.CANCELLED);

        assertEquals(20, product.getStock());

        store.updateOrderStatus(order.id(), OrderStatus.CONFIRMED);

        assertEquals(18, product.getStock());
    }

    @Test
    void categoryCrudWorks() {
        var category = store.createCategory(
            new CategoryRequest("Nueva categoria", "Prueba")
        );

        assertNotNull(category.id());

        var updated = store.updateCategory(
            category.id(),
            new CategoryRequest("Categoria editada", "Editada")
        );

        assertEquals("Categoria editada", updated.name());

        store.deleteCategory(category.id());

        assertFalse(categories.existsById(category.id()));
    }

    @Test
    void duplicateCategoryIsRejected() {
        store.createCategory(
            new CategoryRequest("Categoria duplicada", "")
        );

        assertThrows(ApiException.class, () ->
            store.createCategory(
                new CategoryRequest("Categoria duplicada", "")
            )
        );
    }

    @Test
    void categoryWithProductsCannotBeDeleted() {
        Product product = createProduct(20, 0);

        assertThrows(ApiException.class, () ->
            store.deleteCategory(product.getCategory().getId())
        );
    }

    @Test
    void productCrudAndArchiveWork() {
        Category category = categories.save(
            new Category("Categoria CRUD", "")
        );

        ProductResponse product = store.createProduct(
            new ProductRequest(
                "CRUD-001", "Producto CRUD", "",
                new BigDecimal("10000.00"), "",
                category.getId(), 20, 5, true, 10
            )
        );

        assertEquals(new BigDecimal("9000.00"), product.price());

        ProductResponse updated = store.updateProduct(
            product.id(),
            new ProductRequest(
                "CRUD-001", "Producto editado", "",
                new BigDecimal("10000.00"), "",
                category.getId(), 4, 5, true, 20
            )
        );

        assertEquals("Producto editado", updated.name());
        assertTrue(updated.lowStock());

        store.archiveProduct(product.id());

        assertFalse(store.getAdminProduct(product.id()).active());

        assertThrows(ApiException.class, () ->
            store.getProduct(product.id())
        );
    }

    @Test
    void customerRegistrationWorks() throws Exception {
        mvc.perform(post("/api/auth/register")
            .with(csrf())
            .contentType("application/json")
            .content("""
                {
                  "run":"123456785",
                  "name":"Cliente",
                  "lastname":"Prueba",
                  "email":"registro@gmail.com",
                  "phone":"+56912345678",
                  "region":"Metropolitana",
                  "comuna":"La Florida",
                  "address":"Calle Prueba 123",
                  "password":"Test1234"
                }
                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("CUSTOMER"));

        AppUser saved = users.findByEmailIgnoreCase(
            "registro@gmail.com"
        ).orElseThrow();

        assertTrue(encoder.matches("Test1234", saved.getPassword()));
        assertNotEquals("Test1234", saved.getPassword());
        assertEquals("La Florida", saved.getComuna());
    }
}