package cl.milsabores.api.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    public AppUser customer;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", unique = true)
    public CustomerOrder order;

    @Column(nullable = false, unique = true, length = 26)
    public String buyOrder;

    @Column(nullable = false, length = 61)
    public String sessionId;

    @Column(unique = true, length = 128)
    public String token;

    @Column(nullable = false)
    public Long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public PaymentStatus status = PaymentStatus.CREATED;

    @Column(length = 30)
    public String authorizationCode;

    public Integer responseCode;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();

    public Instant paidAt;

    @Version
    public Long version;
}
