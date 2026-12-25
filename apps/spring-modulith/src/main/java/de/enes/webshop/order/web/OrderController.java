package de.enes.webshop.order.web;

import de.enes.webshop.customer.CurrentCustomerProvider;
import de.enes.webshop.order.model.Checkout;
import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * REST adapter for the order resource, see {@code api/openapi.yaml}.
 * Uses the domain types directly as request and response bodies.
 *
 * <p>The checkout always answers {@code 201 Created} with the stored order: also a cancelled order
 * exists and can be read; its {@code status} and {@code cancellationReason} tell the outcome.
 */
@RestController
@RequestMapping("/orders")
class OrderController {

    static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final OrderService orderService;
    private final CurrentCustomerProvider customers;

    OrderController(final OrderService orderService, final CurrentCustomerProvider customers) {
        this.orderService = orderService;
        this.customers = customers;
    }

    @PostMapping
    ResponseEntity<Order> checkout(final HttpServletRequest request,
                                   @RequestHeader(IDEMPOTENCY_KEY_HEADER) final String idempotencyKey,
                                   @RequestBody final Checkout checkout) {
        Order order = orderService.checkout(customers.currentCustomer(request), idempotencyKey, checkout);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(order.id()).toUri();
        return ResponseEntity.created(location).body(order);
    }

    @GetMapping("/{id}")
    Order getOrder(final HttpServletRequest request, @PathVariable final UUID id) {
        return orderService.findOrder(id, customers.currentCustomer(request))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }
}
