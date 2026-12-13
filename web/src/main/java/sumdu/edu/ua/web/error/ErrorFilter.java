package sumdu.edu.ua.web.error;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.exception.BusinessRuleException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.web.http.Json;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

public class ErrorFilter extends HttpFilter {
    private static final Logger log = LoggerFactory.getLogger(ErrorFilter.class);

    private static final Map<Integer, String> REASONS = Map.of(
            400, "Bad Request", 404, "Not Found", 405, "Method Not Allowed",
            409, "Conflict", 500, "Internal Server Error");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(req, resp);
        } catch (Exception e) {
            Throwable cause = e instanceof ServletException && e.getCause() != null ? e.getCause() : e;
            int status = statusOf(cause);
            String where = req.getMethod() + " " + req.getRequestURI();
            String message = status == 500 ? "internal error" : cause.getMessage();
            if (status >= 500) {
                log.error("{} -> {}", where, status, cause);
            } else {
                log.warn("{} -> {} {}", where, status, cause.getMessage());
            }
            if (!resp.isCommitted()) {
                resp.reset();
                Json.write(resp, status, new ApiError(status, REASONS.getOrDefault(status, "Error"),
                        message, req.getRequestURI(), Instant.now()));
            }
        }
    }

    static int statusOf(Throwable t) {
        if (t instanceof ValidationException) {
            return 400;
        }
        if (t instanceof NotFoundException) {
            return 404;
        }
        if (t instanceof BusinessRuleException) {
            return 409;
        }
        if (t instanceof HttpError h) {
            return h.status();
        }
        return 500;
    }
}
