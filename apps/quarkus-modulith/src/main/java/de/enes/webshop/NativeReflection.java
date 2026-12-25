package de.enes.webshop;

import de.enes.webshop.order.model.CartItem;
import de.enes.webshop.order.model.Checkout;
import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.order.model.OrderLine;
import de.enes.webshop.order.model.ShippingAddress;
import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import de.enes.webshop.shared.Money;
import io.quarkus.runtime.annotations.RegisterForReflection;

/**
 * Domain types that Jackson reads or writes (API bodies, stored events). They live in the
 * framework-free domain modules, so they cannot carry {@code @RegisterForReflection} themselves;
 * the native build (V4) needs them registered here.
 */
@RegisterForReflection(targets = {Product.class, ProductPage.class, Money.class, Order.class, OrderLine.class,
        ShippingAddress.class, Checkout.class, CartItem.class, OrderConfirmed.class})
final class NativeReflection {

    private NativeReflection() {
    }
}
