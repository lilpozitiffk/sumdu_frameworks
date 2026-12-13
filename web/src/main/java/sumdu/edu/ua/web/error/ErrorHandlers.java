package sumdu.edu.ua.web.error;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.exception.BusinessRuleException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;

import java.time.Instant;

public final class ErrorHandlers {
    private static final Logger log = LoggerFactory.getLogger(ErrorHandlers.class);
    private static final String HANDLED = "apiErrorWritten";

    private ErrorHandlers() {
    }

    public static void register(Javalin app) {
        app.exception(ValidationException.class, (e, ctx) -> clientError(ctx, HttpStatus.BAD_REQUEST, e.getMessage()));
        app.exception(NotFoundException.class, (e, ctx) -> clientError(ctx, HttpStatus.NOT_FOUND, e.getMessage()));
        app.exception(BusinessRuleException.class, (e, ctx) -> clientError(ctx, HttpStatus.CONFLICT, e.getMessage()));
        app.exception(Exception.class, (e, ctx) -> {
            if (hasCause(e, JsonProcessingException.class)) {
                clientError(ctx, HttpStatus.BAD_REQUEST, "malformed JSON body");
                return;
            }
            log.error("{} {} -> 500", ctx.method(), ctx.path(), e);
            write(ctx, HttpStatus.INTERNAL_SERVER_ERROR, "internal error");
        });
        app.error(404, ctx -> {
            if (ctx.attribute(HANDLED) == null) {
                log.warn("{} {} -> 404 no route", ctx.method(), ctx.path());
                write(ctx, HttpStatus.NOT_FOUND, "no route for " + ctx.method() + " " + ctx.path());
            }
        });
    }

    private static void clientError(Context ctx, HttpStatus status, String message) {
        log.warn("{} {} -> {} {}", ctx.method(), ctx.path(), status.getCode(), message);
        write(ctx, status, message);
    }

    private static void write(Context ctx, HttpStatus status, String message) {
        ctx.attribute(HANDLED, true);
        ctx.status(status).json(new ApiError(status.getCode(), status.getMessage(), message, ctx.path(), Instant.now()));
    }

    private static boolean hasCause(Throwable t, Class<? extends Throwable> type) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (type.isInstance(c)) {
                return true;
            }
        }
        return false;
    }
}
