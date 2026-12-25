package de.enes.webshop.order.adapter;

import de.enes.webshop.order.model.CartItem;
import de.enes.webshop.order.port.ProductCatalogPort;
import de.enes.webshop.order.port.StockReservationPort;
import de.enes.webshop.product.model.InsufficientStockException;
import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ReservationItem;
import de.enes.webshop.product.service.ProductService;
import de.enes.webshop.shared.Money;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Modulith adapter for the ports to the product domain: calls the product module in-process.
 * In the microservice variant, an HTTP adapter takes its place.
 */
@Component
class InProcessProductAdapter implements ProductCatalogPort, StockReservationPort {

    private final ProductService products;

    InProcessProductAdapter(final ProductService products) {
        this.products = products;
    }

    @Override
    public Map<Long, Money> prices(final Collection<Long> productIds) {
        return products.findProducts(productIds).stream().collect(Collectors.toMap(Product::id, Product::price));
    }

    @Override
    public boolean reserve(final UUID orderId, final List<CartItem> items) {
        try {
            return products.reserve(orderId,
                    items.stream().map(item -> new ReservationItem(item.productId(), item.quantity())).toList())
                    .isReserved();
        } catch (InsufficientStockException e) {
            return false;
        }
    }

    @Override
    public void release(final UUID orderId) {
        products.release(orderId);
    }
}
