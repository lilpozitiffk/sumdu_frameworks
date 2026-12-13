package sumdu.edu.ua.web.http;

import io.javalin.http.Context;
import sumdu.edu.ua.core.exception.ValidationException;

import java.time.Instant;
import java.time.format.DateTimeParseException;

final class Params {
    private Params() {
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

    static int intParam(Context ctx, String name, int def) {
        String v = ctx.queryParam(name);
        if (v == null || v.isBlank()) {
            return def;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(name + " must be a number");
        }
    }

    static Instant instantOrNull(Context ctx, String name) {
        String v = ctx.queryParam(name);
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(name + " must be ISO-8601 instant, e.g. 2026-12-01T00:00:00Z");
        }
    }
}
