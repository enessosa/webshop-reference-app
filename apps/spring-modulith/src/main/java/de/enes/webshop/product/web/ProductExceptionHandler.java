package de.enes.webshop.product.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps the exceptions of the product domain to RFC 9457 problem responses.
 */
@RestControllerAdvice(assignableTypes = ProductController.class)
class ProductExceptionHandler {

    /** The domain rejects invalid input (negative page, blank query) with IllegalArgumentException. */
    @ExceptionHandler
    ProblemDetail invalidInput(final IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
