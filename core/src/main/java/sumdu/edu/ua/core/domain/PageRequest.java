package sumdu.edu.ua.core.domain;

import sumdu.edu.ua.core.exception.ValidationException;

public record PageRequest(int page, int size, Sort sort) {
    public static final int MAX_SIZE = 100;

    public PageRequest {
        if (page < 0) {
            throw new ValidationException("page must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new ValidationException("size must be between 1 and " + MAX_SIZE);
        }
    }

    public int offset() {
        return page * size;
    }
}
