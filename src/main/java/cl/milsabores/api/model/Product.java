package cl.milsabores.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 50)
    private String code;

    @Column
    private Integer criticalStock;


    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false, length = 500)
    private String image;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private long version;

    @Column
    private Integer discountPercent = 0;

    public int getDiscountPercent() {
        return discountPercent == null ? 0 : discountPercent;
    }

    public void setDiscountPercent(Integer discountPercent) {
        this.discountPercent = discountPercent == null ? 0 : discountPercent;
    }

    public BigDecimal getFinalPrice() {
        return price.multiply(
            BigDecimal.valueOf(100 - getDiscountPercent())
        ).divide(
            BigDecimal.valueOf(100),
            2,
            java.math.RoundingMode.HALF_UP
        );
    }

    protected Product() {
    }

    public Product(String name, String description, BigDecimal price, String image, Category category, int stock, boolean active) {
        update(name, description, price, image, category, stock, active);
    }

    public String getCode() {
        return code;
    }

    public Integer getCriticalStock() {
        return criticalStock;
    }

    public boolean isLowStock() {
        return active && criticalStock != null && stock <= criticalStock;
    }

    public void updateInventory(String code, Integer criticalStock) {
        this.code = code;
        this.criticalStock = criticalStock;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getImage() {
        return image;
    }

    public Category getCategory() {
        return category;
    }

    public int getStock() {
        return stock;
    }

    public boolean isActive() {
        return active;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public void update(String name, String description, BigDecimal price, String image, Category category, int stock, boolean active) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.image = image;
        this.category = category;
        this.stock = stock;
        this.active = active;
    }
}
