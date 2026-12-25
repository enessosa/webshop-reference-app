package de.enes.webshop;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Turns the errors that are not specific to a module into problem responses, as Spring does with
 * {@code spring.mvc.problemdetails.enabled}. Module-specific errors are mapped in the resources.
 */
class ProblemMappers {

    /** Same detail as Spring for a body that is not valid JSON or does not fit the expected type. */
    static final String UNREADABLE_BODY = "Failed to read request";

    /**
     * Unknown path, wrong method, missing header, the 400/404 thrown by the resources, and a body that
     * Jackson cannot read (Quarkus wraps that error in a 400).
     */
    @ServerExceptionMapper
    public Response webApplicationException(final WebApplicationException e) {
        String detail = e.getCause() instanceof JacksonException ? UNREADABLE_BODY : e.getMessage();
        return Problem.response(e.getResponse().getStatus(), detail);
    }

    /** A body that Jackson cannot read, if Quarkus passes the error on unwrapped. */
    @ServerExceptionMapper
    public Response unreadableBody(final JacksonException e) {
        return Problem.response(Response.Status.BAD_REQUEST.getStatusCode(), UNREADABLE_BODY);
    }

    /**
     * JSON of the wrong shape (e.g. a string instead of a list). Declared separately because Quarkus
     * has a built-in mapper for this type that answers with an empty body.
     */
    @ServerExceptionMapper
    public Response mismatchedBody(final MismatchedInputException e) {
        return unreadableBody(e);
    }
}
