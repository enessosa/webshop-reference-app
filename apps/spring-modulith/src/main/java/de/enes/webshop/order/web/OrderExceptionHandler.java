package de.enes.webshop.order.web;

import de.enes.webshop.order.model.IdempotencyKeyConflictException;
import de.enes.webshop.order.model.InvalidCartException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps the exceptions of the order domain to RFC 9457 problem responses.
 */
@RestControllerAdvice(assignableTypes = OrderController.class)
class OrderExceptionHandler {

    @ExceptionHandler
    ProblemDetail invalidCart(final InvalidCartException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /** Same key, different content: 422 as in the IETF draft "The Idempotency-Key HTTP Header Field". */
    @ExceptionHandler
    ProblemDetail idempotencyKeyConflict(final IdempotencyKeyConflictException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }

    /**
     * Two requests with the same idempotency key arrived at the same time; the unique constraint
     * let only one of them create the order. The client can repeat the request to get it.
     */
    @ExceptionHandler
    ProblemDetail concurrentRequest(final DataIntegrityViolationException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "A request with the same idempotency key is being processed; repeat the request");
    }
}
