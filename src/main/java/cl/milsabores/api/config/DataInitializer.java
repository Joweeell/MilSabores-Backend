package cl.milsabores.api.config;

import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.model.Category;
import cl.milsabores.api.model.Product;
import cl.milsabores.api.model.Role;
import cl.milsabores.api.repository.CategoryRepository;
import cl.milsabores.api.repository.ProductRepository;
import cl.milsabores.api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataInitializer {
    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner seedData(
            CategoryRepository categories,
            ProductRepository products,
            UserRepository users,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email}") String adminEmail,
            @Value("${app.admin.password}") String adminPassword,
            @Value("${app.admin.name}") String adminName) {
        return args -> {
            if (categories.count() == 0) {
                for (String name : List.of("Tortas", "Cheesecake", "Individual", "Tradicional")) {
                    categories.save(new Category(name, "Productos de " + name.toLowerCase() + "."));
                }
            }

            if (products.count() == 0) {
                Category tortas = categories.findAll().stream().filter(c -> c.getName().equals("Tortas")).findFirst().orElseThrow();
                Category cheesecake = categories.findAll().stream().filter(c -> c.getName().equals("Cheesecake")).findFirst().orElseThrow();
                Category individual = categories.findAll().stream().filter(c -> c.getName().equals("Individual")).findFirst().orElseThrow();
                Category tradicional = categories.findAll().stream().filter(c -> c.getName().equals("Tradicional")).findFirst().orElseThrow();
                products.save(new Product("Torta Mil Hojas", "Masa crocante, crema pastelera y frutos rojos.", new BigDecimal("18990"), "https://images.unsplash.com/photo-1578985545062-69928b1d9587?auto=format&fit=crop&w=700&q=85", tortas, 20, true));
                products.save(new Product("Pastel Chocolate", "Chocolate intenso con relleno suave.", new BigDecimal("16990"), "https://images.unsplash.com/photo-1606313564200-e75d5e30476c?auto=format&fit=crop&w=700&q=85", tortas, 20, true));
                products.save(new Product("Cheesecake Frutos Rojos", "Queso crema y salsa artesanal de berries.", new BigDecimal("14590"), "https://images.unsplash.com/photo-1567171466295-4afa63d45416?auto=format&fit=crop&w=700&q=85", cheesecake, 20, true));
                products.save(new Product("Cupcakes Variados", "Caja de 4 cupcakes decorados.", new BigDecimal("3490"), "https://images.unsplash.com/photo-1587668178277-295251f900ce?auto=format&fit=crop&w=700&q=85", individual, 20, true));
                products.save(new Product("Kuchen de Manzana", "Receta familiar con manzana fresca.", new BigDecimal("9990"), "/images/productos/kuchen-manzana.jpg", tradicional, 20, true));
                products.save(new Product("Brownie con Nueces", "Brownie húmedo, chocolate y nueces.", new BigDecimal("3200"), "https://images.unsplash.com/photo-1606313564200-e75d5e30476c?auto=format&fit=crop&w=700&q=85", individual, 20, true));
                products.save(new Product("Pie de Limón", "Merengue suave y relleno de limón.", new BigDecimal("11990"), "https://images.unsplash.com/photo-1519915028121-7d3463d20b13?auto=format&fit=crop&w=700&q=85", tradicional, 20, true));
                products.save(new Product("Macarons Caja 6", "Selección de sabores surtidos.", new BigDecimal("6500"), "https://images.unsplash.com/photo-1569864358642-9d1684040f43?auto=format&fit=crop&w=700&q=85", individual, 20, true));
            }

            // Completar codigos de productos existentes.
            for (Product product : products.findAll()) {
                if (product.getCode() == null || product.getCode().isBlank()) {

                    String code = String.format("MS-%04d", product.getId());

                    while (products.findByCodeIgnoreCase(code).isPresent()) {
                        code = "MS-" + java.util.UUID.randomUUID()
                                .toString().substring(0, 12)
                                .toUpperCase(java.util.Locale.ROOT);
                    }

                    product.updateInventory(code, product.getCriticalStock());
                    products.save(product);

                    logger.info("Codigo asignado al producto {}: {}",
                            product.getId(), code);
                }
            }

            if (adminEmail.isBlank() || adminPassword.isBlank()) {
                logger.warn("No se creó la cuenta administradora: define ADMIN_EMAIL y ADMIN_PASSWORD en el entorno.");
            } else if (!users.existsByEmailIgnoreCase(adminEmail.trim())) {
                users.save(new AppUser(adminName, "Administrador", adminEmail.trim(), "", null, passwordEncoder.encode(adminPassword), Role.ADMIN));
                logger.info("Cuenta administradora inicial creada para {}.", adminEmail.trim());
            }
        };
    }
}
