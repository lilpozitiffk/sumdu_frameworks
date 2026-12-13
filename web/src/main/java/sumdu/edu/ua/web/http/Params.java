package sumdu.edu.ua.web.http;

import jakarta.servlet.http.HttpServletRequest;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;

import java.time.Instant;
import java.time.format.DateTimeParseException;

final class Params {
    private Params() {
    }

    static String[] parts(HttpServletRequest req) {
        String path = req.getPathInfo();
        if (path == null || path.equals("/")) {
            return new String[0];
        }
        return path.substring(1).split("/");
    }

    static long id(String s) {
        try {
            long v = Long.parseLong(s);
            if (v < 1) {
                throw new NumberFormatException();
            }
            return v;
        } catch (NumberFormatException e) {
            throw new ValidationException("id must be a positive number: " + s);
        }
    }

    static long requiredId(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) {
            throw new ValidationException(name + " is required");
        }
        return id(v.trim());
    }

    static int intParam(HttpServletRequest req, String name, int def) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) {
            return def;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(name + " must be a number");
        }
    }

    static Integer intOrNull(String v, String name) {
        try {
            return v == null || v.isBlank() ? null : Integer.valueOf(v.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(name + " must be a number");
        }
    }

    static Instant instantOrNull(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(name + " must be ISO-8601 instant, e.g. 2026-12-01T00:00:00Z");
        }
    }

    static NotFoundException noRoute(HttpServletRequest req) {
        return new NotFoundException("no route for " + req.getMethod() + " " + req.getRequestURI());
    }
}
