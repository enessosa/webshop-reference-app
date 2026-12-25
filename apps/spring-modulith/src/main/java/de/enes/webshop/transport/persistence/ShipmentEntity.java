package de.enes.webshop.transport.persistence;

import de.enes.webshop.order.model.ShippingAddress;
import de.enes.webshop.transport.model.Shipment;
import de.enes.webshop.transport.model.ShipmentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA mapping of a shipment (table {@code shipment}).
 */
@Entity
@Table(name = "shipment")
class ShipmentEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Column(name = "ship_name", nullable = false)
    private String name;

    @Column(name = "ship_street", nullable = false)
    private String street;

    @Column(name = "ship_postal_code", nullable = false)
    private String postalCode;

    @Column(name = "ship_city", nullable = false)
    private String city;

    @Column(name = "ship_country", nullable = false)
    private String country;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShipmentStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ShipmentEntity() {
        // for JPA
    }

    ShipmentEntity(final Shipment shipment) {
        ShippingAddress address = shipment.shippingAddress();
        this.id = shipment.id();
        this.orderId = shipment.orderId();
        this.name = address.name();
        this.street = address.street();
        this.postalCode = address.postalCode();
        this.city = address.city();
        this.country = address.country();
        this.status = shipment.status();
        this.createdAt = shipment.createdAt();
    }

    Shipment toDomain() {
        return new Shipment(id, orderId, new ShippingAddress(name, street, postalCode, city, country), status,
                createdAt);
    }
}
