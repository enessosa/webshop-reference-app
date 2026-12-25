package de.enes.webshop.order.web;

import de.enes.webshop.Problem;
import de.enes.webshop.customer.CurrentCustomerProvider;
import de.enes.webshop.order.model.Checkout;
import de.enes.webshop.order.model.IdempotencyKeyConflictException;
import de.enes.webshop.order.model.InvalidCartException;
import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.service.OrderService;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/**
 * REST adapter for the order resource, see {@code api/openapi.yaml}.
 * Uses the domain types directly as request and response bodies.
 *
 * <p>The checkout always answers {@code 201 Created} with the stored order: also a cancelled order
 * exists and can be read; its {@code status} and {@code cancellationReason} tell the outcome.
 *
 * <p>Headers and path parameters are read as strings and checked here: JAX-RS would answer a
 * malformed UUID with 404, the contract requires 400.
 */
@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
class OrderResource {

    static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final OrderService orderService;
    private final CurrentCustomerProvider customers;

    OrderResource(final OrderService orderService, final CurrentCustomerProvider customers) {
        this.orderService = orderService;
        this.customers = customers;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response checkout(@Context final HttpHeaders headers, @Context final UriInfo uri, final Checkout checkout) {
        String idempotencyKey = headers.getHeaderString(IDEMPOTENCY_KEY_HEADER);
        if (idempotencyKey == null) {
            throw new BadRequestException("Required header '" + IDEMPOTENCY_KEY_HEADER + "' is not present.");
        }
        if (checkout == null) {
            throw new BadRequestException("Failed to read request");   // same detail as Spring
        }
        Order order = orderService.checkout(customers.currentCustomer(headers), idempotencyKey, checkout);
        return Response.created(uri.getAbsolutePathBuilder().path(order.id().toString()).build())
                .entity(order)
                .build();
    }

    @GET
    @Path("/{id}")
    public Order getOrder(@Context final HttpHeaders headers, @PathParam("id") final String id) {
        UUID orderId = parse(id);
        return orderService.findOrder(orderId, customers.currentCustomer(headers))
                .orElseThrow(() -> new NotFoundException("Order not found"));
    }

    @ServerExceptionMapper
    public Response invalidCart(final InvalidCartException e) {
        return Problem.response(Response.Status.BAD_REQUEST.getStatusCode(), e.getMessage());
    }

    /** Same key, different content: 422 as in the IETF draft "The Idempotency-Key HTTP Header Field". */
    @ServerExceptionMapper
    public Response idempotencyKeyConflict(final IdempotencyKeyConflictException e) {
        return Problem.response(422, e.getMessage());
    }

    /**
     * Two requests with the same idempotency key arrived at the same time; the unique constraint
     * let only one of them create the order. The client can repeat the request to get it.
     */
    @ServerExceptionMapper
    public Response concurrentRequest(final ConstraintViolationException e) {
        return Problem.response(Response.Status.CONFLICT.getStatusCode(),
                "A request with the same idempotency key is being processed; repeat the request");
    }

    private static UUID parse(final String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Failed to convert 'id' with value: '" + id + "'");
        }
    }
}
