package de.enes.webshop;

import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Error as RFC 9457 problem details, written exactly as the Spring variant writes its
 * {@code ProblemDetail}: {@code type} is {@code about:blank} and therefore left out, the fields come
 * in alphabetical order.
 *
 * @param detail what went wrong
 * @param status the HTTP status
 * @param title  the reason phrase of the status
 */
@RegisterForReflection
public record Problem(String detail, int status, String title) {

    /** Media type of problem responses. */
    public static final String MEDIA_TYPE = "application/problem+json";

    /**
     * Creates a problem response.
     *
     * @param status the HTTP status
     * @param detail what went wrong
     * @return the response with an {@code application/problem+json} body
     */
    public static Response response(final int status, final String detail) {
        Response.StatusType statusType = Response.Status.fromStatusCode(status);
        String title = statusType != null ? statusType.getReasonPhrase() : "HTTP " + status;
        return Response.status(status)
                .type(MediaType.valueOf(MEDIA_TYPE))
                .entity(new Problem(detail, status, title))
                .build();
    }
}
