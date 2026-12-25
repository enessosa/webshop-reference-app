package de.enes.webshop.payment.persistence;

import de.enes.webshop.payment.model.Payment;
import de.enes.webshop.payment.model.PaymentStatus;
import de.enes.webshop.shared.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA mapping of a payment (table {@code payment}).
 */
@Entity
@Table(name = "payment")
class PaymentEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PaymentEntity() {
        // for JPA
    }

    PaymentEntity(final Payment payment) {
        this.id = payment.id();
        this.orderId = payment.orderId();
        this.amount = payment.amount().amount();
        this.status = payment.status();
        this.createdAt = payment.createdAt();
    }

    Payment toDomain() {
        return new Payment(id, orderId, Money.euros(amount), status, createdAt);
    }
}
