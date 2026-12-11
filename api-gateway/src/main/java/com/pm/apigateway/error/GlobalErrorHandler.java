package com.pm.apigateway.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.util.concurrent.TimeoutException;

@Component
@Order(-2)
public class GlobalErrorHandler implements ErrorWebExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalErrorHandler.class);

    private static final byte[] FALLBACK_ERROR_BODY = """
            {
              "success": false,
              "data": null,
              "error": {
                "code": "GATEWAY_ERROR",
                "message": "Something went wrong",
                "timestamp": null
              }
            }
            """.getBytes(java.nio.charset.StandardCharsets.UTF_8);

    private final ObjectMapper objectMapper;

    public GlobalErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(
            ServerWebExchange exchange,
            Throwable exception
    ) {

        if (exchange.getResponse().isCommitted()) {
            return Mono.error(exception);
        }

        ErrorDetails details = resolveError(exception);

        if (details.status().is5xxServerError()) {
            log.error(
                    "Gateway request failed with status {}",
                    details.status().value(),
                    exception
            );
        } else {
            log.warn(
                    "Gateway request rejected with status {}: {}",
                    details.status().value(),
                    details.code()
            );
        }

        ApiResponse<Object> response = ApiResponse.error(
                details.code(),
                details.message()
        );

        byte[] body;

        try {
            body = objectMapper.writeValueAsBytes(response);
        } catch (Exception serializationException) {
            log.error(
                    "Could not serialize gateway error response",
                    serializationException
            );

            body = FALLBACK_ERROR_BODY;
        }

        exchange.getResponse().setStatusCode(details.status());

        exchange.getResponse()
                .getHeaders()
                .setContentType(MediaType.APPLICATION_JSON);

        exchange.getResponse()
                .getHeaders()
                .setCacheControl("no-store");

        var buffer = exchange.getResponse()
                .bufferFactory()
                .wrap(body);

        return exchange.getResponse().writeWith(
                Mono.just(buffer)
        );
    }

    private ErrorDetails resolveError(Throwable exception) {

        Throwable cause = findCause(exception, ResponseStatusException.class);

        if (cause instanceof ResponseStatusException responseStatusException) {

            HttpStatusCode status = responseStatusException.getStatusCode();

            return new ErrorDetails(
                    status,
                    "REQUEST_ERROR",
                    messageFor(status)
            );
        }

        if (findCause(exception, AccessDeniedException.class) != null) {
            return new ErrorDetails(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "You do not have permission to perform this action"
            );
        }

        if (findCause(exception, TimeoutException.class) != null) {
            return new ErrorDetails(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "GATEWAY_TIMEOUT",
                    "The service took too long to respond"
            );
        }

        if (findCause(exception, ConnectException.class) != null) {
            return new ErrorDetails(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_UNAVAILABLE",
                    "The requested service is currently unavailable"
            );
        }

        return new ErrorDetails(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "GATEWAY_ERROR",
                "Something went wrong"
        );
    }

    private String messageFor(HttpStatusCode status) {

        if (status.value() == 400) {
            return "The request could not be processed";
        }

        if (status.value() == 401) {
            return "Authentication is required";
        }

        if (status.value() == 403) {
            return "You do not have permission to perform this action";
        }

        if (status.value() == 404) {
            return "The requested resource was not found";
        }

        if (status.value() == 405) {
            return "The requested method is not supported";
        }

        if (status.value() == 429) {
            return "Too many requests. Please try again later";
        }

        return "The request could not be completed";
    }

    private Throwable findCause(
            Throwable exception,
            Class<? extends Throwable> expectedType
    ) {

        Throwable current = exception;

        while (current != null) {

            if (expectedType.isInstance(current)) {
                return current;
            }

            if (current.getCause() == current) {
                break;
            }

            current = current.getCause();
        }

        return null;
    }

    private record ErrorDetails(
            HttpStatusCode status,
            String code,
            String message
    ) {
    }
}
