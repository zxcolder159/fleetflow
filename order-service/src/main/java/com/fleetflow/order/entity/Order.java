package com.fleetflow.order.entity;

import com.fleetflow.order.enums.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "order_seq_gen")
    @SequenceGenerator(name = "order_seq_gen", sequenceName = "order_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false)
    private UUID customerId;

    private UUID courierId;

    @Column(nullable = false, columnDefinition = "text")
    private String pickupAddress;

    @Column(nullable = false, columnDefinition = "text")
    private String deliveryAddress;

    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal pickupLatitude;

    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal pickupLongitude;

    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal deliveryLatitude;

    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal deliveryLongitude;

    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal price;

    @Column(nullable = false, columnDefinition = "text")
    private String currency;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.CREATED;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;
}
