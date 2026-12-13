package sumdu.edu.ua.core.domain;

import sumdu.edu.ua.core.exception.ValidationException;

public record Sort(String field, boolean ascending) {
    public static Sort parse(String raw, String defaultField) {
        if (raw == null || raw.isBlank()) {
            return new Sort(defaultField, true);
        }
        String[] parts = raw.split(",");
        String field = parts[0].trim();
        if (field.isEmpty() || parts.length > 2) {
            throw new ValidationException("sort must look like field or field,asc|desc");
        }
        boolean asc = true;
        if (parts.length == 2) {
            String dir = parts[1].trim().toLowerCase();
            if (dir.equals("desc")) {
                asc = false;
            } else if (!dir.equals("asc")) {
                throw new ValidationException("sort direction must be asc or desc");
            }
        }
        return new Sort(field, asc);
    }
}
